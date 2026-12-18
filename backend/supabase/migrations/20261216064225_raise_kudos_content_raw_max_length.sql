-- F007_KudosCompose (Kudo rich text and @mention): kudos.content now holds a Markdown subset (bold, italic, strike,
-- numbered list, link, quote, mention @[Full Name](sunner-uuid)), so the stored string is longer than the text a reader
-- sees. The visible limit (<= 1000, counted on the parsed text) is the app's (BR-031); the database bounds the raw string.
--   FR-013 / BR-031  kudos_content_max_length: char_length(content) <= 4000 (was 1000). Dropped and re-added in one
--           ALTER TABLE; every existing row passed 1000, so it passes 4000 (the validation scan holds an ACCESS EXCLUSIVE
--           lock on kudos while it runs; fine at the current size). title and anonymous_name bounds do not change.
--   FR-609 / A8  send_kudos recreated with CREATE OR REPLACE from 20261214015313 section 4, identical except
--           char_length(v_content) <= 1000 -> <= 4000 (still counted after btrim, like before). Same 7 parameters and
--           return type, SECURITY DEFINER, search_path = '', the anonymous-sign-in JWT guard, the sender from the
--           top-level JWT email, idempotency on p_id and the fixed P0001 messages (sender_not_found, invalid_kudos,
--           kudos_id_unavailable). The function still treats content as an opaque string: no Markdown parsing, no
--           visible-length or mention check (functional-spec RISK-06, RISK-08). CREATE OR REPLACE keeps the owner, the
--           ACL and the comment; the EXECUTE revoke / grant is re-asserted below so the migration states it on its own.
-- No table, column, view, signature, grant or seed change.
-- Contract: plans/261215-1500-kudo-rich-text-mention/integration-contract.md § 4 (KUDOS_CONTENT_RAW_MAX_LENGTH = 4000).
-- Tests: kudos_send_rpc.test.sql (raw 4000 accepted / 4001 refused at the function and at the table, a 1001-character
-- Markdown content stored as is, and definer, search_path, grants, a single overload and the anonymous-JWT guard kept).
--
-- Deploy order: a wider bound refuses nothing that was accepted, so this can ship before the app build that sends
-- Markdown; that build needs it first (a raw content over 1000 would fail with invalid_kudos). Human sign-off before any
-- non-local deploy.
--
-- Down path (no down migration is shipped; run as a new migration). Possible only while no row is longer than 1000:
--   select max(char_length(content)) from public.kudos;   -- must be <= 1000, else the ADD CONSTRAINT below fails
--   alter table public.kudos drop constraint kudos_content_max_length,
--     add constraint kudos_content_max_length check (char_length(content) <= 1000);
--   then CREATE OR REPLACE public.send_kudos with the body of 20261214015313 section 4 (bound 1000), and re-assert
--   revoke execute ... from public, anon / grant execute ... to authenticated as in section 3 below.

-- 1. Raw length CHECK on content (FR-013, BR-031).
alter table public.kudos
  drop constraint kudos_content_max_length,
  add constraint kudos_content_max_length check (char_length(content) <= 4000);

-- 2. send_kudos, copied from 20261214015313 section 4; only the content bound changes (FR-609).
create or replace function public.send_kudos(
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
       and v_content ~ '\S' and char_length(v_content) <= 4000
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

-- 3. EXECUTE: authenticated only, re-asserted (unchanged from 20261214015313 section 6).
revoke execute on function public.send_kudos(uuid, uuid, text, text, uuid[], boolean, text) from public, anon;
grant execute on function public.send_kudos(uuid, uuid, text, text, uuid[], boolean, text) to authenticated;
