-- F007_KudosCompose (Write Kudo screen): the app's first write path for Kudos content. A sunner sends a Kudos through
-- public.send_kudos, uploads up to five JPEGs into the private bucket kudos-images as <kudos_id>/<1..5>.jpg, then records
-- them through public.record_kudos_images; the recipient list comes from the view kudos_recipient_options.
-- No table, column or seed change; kudos, sunners, kudos_hashtags and kudos_images keep their grants (writes go through
-- the definer functions only).
--   FR-012 / FR-013  two length CHECKs on kudos, counted in characters like kudos_anonymous_name_valid: title NULL or
--           <= 100 (old rows without a title stay legal; the function requires one), content <= 1000. Seed maximums
--           checked: title 13, content 194 (clarifications.md 2026-12-13), so the constraints validate on the seed; a
--           shared database holding a longer row stops this migration (nothing is truncated).
--   FR-014 / FR-605  kudos_recipient_options: id, full_name, department_code of every sunner except the caller
--           (lower(email) <> lower(top-level JWT email)), and only when the caller is itself a sunner (a Google account
--           that is no sunner reads no row); no email, no user_id; no email claim = no row. Owner rights
--           (security_invoker = false, written explicitly) because sunners stays closed; SELECT for authenticated only.
--           As a single-table view Postgres treats it as auto-updatable, so the SELECT-only grant is what closes writes
--           (pgTAP: UPDATE / DELETE through it fail 42501).
--   FR-606 / FR-609 / BR-020..BR-024 / BR-030  send_kudos(p_id, ...) returns the Kudos id. Sender = the sunner whose
--           lower(email) = lower(auth.jwt() ->> 'email') (top-level claim, never user_metadata, never a parameter).
--           An anonymous-sign-in JWT (is_anonymous true) has no sender, even with a sunner's email in it: sender_not_found,
--           as in is_kudos_sender (so record_kudos_images and the upload policy refuse it too).
--           Re-checks what the app checks: id given, receiver given and not the caller, title and content non-blank and
--           <= 100 / <= 1000 characters after btrim, 1..5 hashtags after de-duplication (no NULL id), anonymous name
--           non-blank and <= 50 after btrim; anonymous_name is stored NULL when not anonymous. An unknown receiver or
--           hashtag fails on its FK (23503, the Kudos row goes with it) and the CHECKs (23514) stay the last layer.
--           Idempotent on p_id: insert ... on conflict (id) do nothing; an id already used by the same sender returns it
--           and writes nothing (resent fields and hashtags are ignored, RISK-01), by another sender raises
--           kudos_id_unavailable; concurrent calls with one id serialise on the PK. Errors are P0001 with the fixed
--           messages sender_not_found, invalid_kudos, kudos_id_unavailable (one toast in the app, technical-spec § 5.3 q1).
--   FR-016 / FR-607  storage policy kudos_images_objects_insert_own_kudos: INSERT for authenticated when bucket_id =
--           'kudos-images', name = <36 of [0-9a-f-]>/<1..5>.jpg and public.is_kudos_sender(<folder>). No UPDATE or DELETE
--           policy: an upload never overwrites (the app sends no upsert) and nothing is deleted through the API. Orphan
--           objects (upload ok, record step failed) are accepted in v1 (RISK-02).
--   § 5.3 q3  is_kudos_sender(p_folder text): true only when the folder is the id of a Kudos sent by the caller; false
--           alike for non-uuid text, an unknown id and another sender's Kudos, so it answers only what the caller already
--           knows (as kudos_feed.sent_by_me) and leaks no existence. The uuid cast sits inside the function behind a
--           pattern check: a policy expression does not short-circuit reliably and a cast error would surface as a 500.
--   FR-608 / BR-028  record_kudos_images(p_kudos_id, p_storage_paths): the caller must be the sender (is_kudos_sender);
--           every path must be exactly <p_kudos_id>/<1..5>.jpg, appear once and name an existing object of bucket
--           kudos-images; position = the digit in the name. Any miss raises P0001 invalid_image_path and writes nothing;
--           a position that already has a row fails on the PK (23505); an empty list writes nothing.
-- Why SECURITY DEFINER: authenticated has no grant on kudos, sunners, kudos_hashtags (F005) and no write grant on
-- kudos_images, and a storage policy runs with the caller's rights. All three functions set search_path = '' and use
-- schema-qualified names, so no object of the caller can stand in for ours. Supabase grants EXECUTE on new functions to
-- PUBLIC, anon and authenticated, so it is revoked from public and anon and granted to authenticated only.
-- Accepted Supabase lint: "security definer view" (kudos_recipient_options, like the five F005 views) and "security
-- definer function executable by authenticated" (all three, on purpose: every check lives in the function body).
-- § 5.3 q2, verified 2026-12-14 on the local stack (CLI 3.4.0, storage-api v1.98.8, Postgres 17): the function owner
-- postgres has rolbypassrls and SELECT on storage.objects (owned by supabase_storage_admin, RLS on), so the definer
-- function reads every object row without a policy of its own; storage.objects.name carries no bucket prefix (seed rows
-- are bucket_id 'kudos-images', name '<kudos_id>/<n>.jpg'); an uploaded object is visible to the next request (live
-- smoke: upload 200, then record_kudos_images 204). No storage.objects grant or policy is added for the functions.
-- Contract: plans/261213-1058-write-kudo-screen/integration-contract.md § 3. Tests: kudos_send_rpc.test.sql,
-- kudos_recipient_options.test.sql, kudos_image_upload_policy.test.sql.
--
-- Deploy order: additive only (an older app build calls none of this), but the app build that sends Kudos needs this
-- migration first. Human sign-off before any non-local deploy.
--
-- Down path (no down migration is shipped; run as a new migration, no data migration needed):
--   drop policy kudos_images_objects_insert_own_kudos on storage.objects;
--   drop function public.record_kudos_images(uuid, text[]);
--   drop function public.send_kudos(uuid, uuid, text, text, uuid[], boolean, text);
--   drop function public.is_kudos_sender(text);   -- after the policy and record_kudos_images that call it
--   drop view public.kudos_recipient_options;
--   alter table public.kudos drop constraint kudos_title_max_length, drop constraint kudos_content_max_length;

-- 1. Length CHECKs (FR-013).
alter table public.kudos
  add constraint kudos_title_max_length check (title is null or char_length(title) <= 100),
  add constraint kudos_content_max_length check (char_length(content) <= 1000);

-- 2. Recipient options (FR-014), owner rights, the caller left out.
create view public.kudos_recipient_options with (security_invoker = false) as
select s.id,
       s.full_name,
       s.department_code
  from public.sunners s
 where lower(s.email) <> (select lower(auth.jwt() ->> 'email'))
   and exists (select 1 from public.sunners me where lower(me.email) = (select lower(auth.jwt() ->> 'email')));

comment on view public.kudos_recipient_options is
  'Write Kudo recipient list (F007), owner rights: every sunner but the caller (JWT email), empty unless the caller is a sunner, no email; SELECT for authenticated.';

revoke all on table public.kudos_recipient_options from anon, authenticated;
grant select on table public.kudos_recipient_options to authenticated;

-- 3. "Is the caller the sender of the Kudos whose id is this text?" for the storage policy and record_kudos_images.
create function public.is_kudos_sender(p_folder text)
returns boolean
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  -- An anonymous-sign-in JWT is never a sender, whatever email it carries.
  caller_email text := case when coalesce((auth.jwt() ->> 'is_anonymous')::boolean, false) then null
                            else lower(nullif(auth.jwt() ->> 'email', '')) end;
begin
  if caller_email is null
     or p_folder is null
     or p_folder !~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$' then
    return false;
  end if;

  return exists (
    select 1
      from public.kudos k
      join public.sunners s on s.id = k.sender_id
     where k.id = p_folder::uuid
       and lower(s.email) = caller_email
  );
end;
$$;

comment on function public.is_kudos_sender(text) is
  'True when the text is the id of a Kudos sent by the caller (JWT email), else false, never an error (F007 FR-607).';

-- 4. Send one Kudos with its hashtags in one call (FR-606, FR-609, BR-020..BR-024, BR-030).
create function public.send_kudos(
  p_id uuid,
  p_receiver_id uuid,
  p_title text,
  p_content text,
  p_hashtag_ids uuid[],
  p_is_anonymous boolean,
  p_anonymous_name text
)
returns uuid
language plpgsql
volatile
security definer
set search_path = ''
as $$
declare
  -- An anonymous-sign-in JWT is never a sender, whatever email it carries.
  caller_email text := case when coalesce((auth.jwt() ->> 'is_anonymous')::boolean, false) then null
                            else lower(nullif(auth.jwt() ->> 'email', '')) end;
  v_title text := btrim(p_title);
  v_content text := btrim(p_content);
  v_name text := case when p_is_anonymous then btrim(p_anonymous_name) end;
  v_sender_id uuid;
  v_hashtag_ids uuid[];
  v_inserted_id uuid;
  v_existing_sender_id uuid;
begin
  if caller_email is not null then
    select s.id into v_sender_id from public.sunners s where lower(s.email) = caller_email;
  end if;
  if v_sender_id is null then
    raise exception using errcode = 'P0001', message = 'sender_not_found';
  end if;

  select array_agg(distinct h) into v_hashtag_ids from unnest(p_hashtag_ids) as h;

  -- coalesce(..., false): any NULL along the way counts as invalid.
  if not coalesce(
       p_id is not null
       and p_receiver_id is not null and p_receiver_id <> v_sender_id
       and v_title ~ '\S' and char_length(v_title) <= 100
       and v_content ~ '\S' and char_length(v_content) <= 1000
       and p_is_anonymous is not null
       and (not p_is_anonymous or (v_name ~ '\S' and char_length(v_name) <= 50))
       and p_hashtag_ids is not null and array_position(p_hashtag_ids, null) is null
       and cardinality(v_hashtag_ids) between 1 and 5,
       false) then
    raise exception using errcode = 'P0001', message = 'invalid_kudos';
  end if;

  insert into public.kudos (id, sender_id, receiver_id, title, content, is_anonymous, anonymous_name)
  values (p_id, v_sender_id, p_receiver_id, v_title, v_content, p_is_anonymous, v_name)
  on conflict (id) do nothing
  returning id into v_inserted_id;

  if v_inserted_id is null then
    select k.sender_id into v_existing_sender_id from public.kudos k where k.id = p_id;
    if v_existing_sender_id is distinct from v_sender_id then
      raise exception using errcode = 'P0001', message = 'kudos_id_unavailable';
    end if;
    return p_id;
  end if;

  insert into public.kudos_hashtags (kudos_id, hashtag_id)
  select p_id, h from unnest(v_hashtag_ids) as h;

  return p_id;
end;
$$;

comment on function public.send_kudos(uuid, uuid, text, text, uuid[], boolean, text) is
  'Creates a Kudos from the caller (JWT email) with 1..5 hashtags in one call; idempotent on p_id per sender (F007).';

-- 5. Record the uploaded images of the caller's own Kudos (FR-608, BR-028).
create function public.record_kudos_images(p_kudos_id uuid, p_storage_paths text[])
returns void
language plpgsql
volatile
security definer
set search_path = ''
as $$
begin
  if p_kudos_id is null
     or p_storage_paths is null
     or not public.is_kudos_sender(p_kudos_id::text)
     or exists (
       select 1
         from unnest(p_storage_paths) as p (path)
        where p.path is null
           or p.path !~ ('^' || p_kudos_id::text || '/[1-5]\.jpg$')
           or not exists (select 1 from storage.objects o where o.bucket_id = 'kudos-images' and o.name = p.path)
     )
     or cardinality(p_storage_paths) <> (select count(distinct p.path) from unnest(p_storage_paths) as p (path)) then
    raise exception using errcode = 'P0001', message = 'invalid_image_path';
  end if;

  insert into public.kudos_images (kudos_id, position, storage_path)
  select p_kudos_id, substring(p.path from '/([1-5])\.jpg$')::smallint, p.path
    from unnest(p_storage_paths) as p (path);
end;
$$;

comment on function public.record_kudos_images(uuid, text[]) is
  'Writes kudos_images rows for existing kudos-images objects <kudos_id>/<1..5>.jpg of a Kudos the caller sent (F007).';

-- 6. EXECUTE: authenticated only (Supabase's default privileges also grant it to PUBLIC and anon).
revoke execute on function public.is_kudos_sender(text),
  public.send_kudos(uuid, uuid, text, text, uuid[], boolean, text),
  public.record_kudos_images(uuid, text[])
  from public, anon;
grant execute on function public.is_kudos_sender(text),
  public.send_kudos(uuid, uuid, text, text, uuid[], boolean, text),
  public.record_kudos_images(uuid, text[])
  to authenticated;

-- 7. Uploads into kudos-images: only <id of a Kudos the caller sent>/<1..5>.jpg; still no UPDATE / DELETE policy.
create policy kudos_images_objects_insert_own_kudos on storage.objects
  for insert
  to authenticated
  with check (
    bucket_id = 'kudos-images'
    and name ~ '^[0-9a-f-]{36}/[1-5]\.jpg$'
    and public.is_kudos_sender(split_part(name, '/', 1))
  );
