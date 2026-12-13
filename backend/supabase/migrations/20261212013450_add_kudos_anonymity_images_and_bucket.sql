-- F005_KudosBoard (Kudo detail screen): anonymous senders, up to five images per Kudos, the private bucket that holds
-- the image files, and kudos_feed masking the sender of an anonymous Kudos everywhere it is listed.
--   FR-009 / D043  kudos.is_anonymous (default false) and kudos.anonymous_name; an anonymous Kudos must carry a name with
--           at least one non-whitespace character and at most 50 characters (characters, not bytes). The CHECK says
--           `anonymous_name is not null` on purpose: a bare `btrim(anonymous_name) <> ''` is NULL for a NULL name, and
--           a CHECK that evaluates to NULL passes. `~ '\S'` (as FR-007's constraints) also refuses tab/newline-only names.
--   FR-010  kudos_images: 0..5 ordered images per Kudos, PK (kudos_id, position), position 1..5, on delete cascade.
--           Readable by authenticated (images are not personal data: storage_path is <kudos_id>/<position>.<ext>,
--           never sender data, RISK-11), nothing for anon, no API write.
--   FR-010 / FR-601  bucket kudos-images is private; one SELECT policy on storage.objects for authenticated, scoped to
--           the bucket; no INSERT/UPDATE/DELETE policy, so nobody writes through the API (the seed files are uploaded
--           by the CLI with admin rights, see backend/README.md). The bucket row is created here, not only in
--           config.jsonc, so a database built from migrations alone (non-local) has it too. The insert is an upsert
--           (`on conflict (id) do update`): a kudos-images bucket that already exists as public is made private again and
--           gets the same MIME allow-list, so the config.jsonc block (same values) and a hand-made bucket both end up
--           private. file_size_limit is not set here (the insert does not set it); the project-wide limit applies.
--   FR-291 / BR-015  kudos_feed is the only view with sender identity (the other four were reviewed: Spotlight lists
--           receivers, my_stats is the caller's own, gifts and departments are not tied to a Kudos), so only it is
--           rewritten: for an anonymous Kudos sender_id, sender_name, sender_department, sender_title_badge and
--           sender_kudos_received are NULL for EVERY caller, the sender included. The CASE sits in the view, so a filter
--           or an order on those columns only ever sees NULL. Two columns are appended (create or replace keeps every
--           existing name, type and position): is_anonymous and anonymous_name (NULL when not anonymous).
--   FR-292 / BR-016  sent_by_me is still computed from the real sender's email inside the view, so the sender alone
--           sees the Kudos as theirs (heart disabled); the F006 trigger and kudos_my_stats read the base tables and
--           are unchanged (self-heart P0001, Kudos sent and hearts received still counted).
-- The view keeps its owner's rights (security_invoker = false, written explicitly; Supabase's linter reports it as a
-- "security definer view": accepted, see 20261209201000_create_kudos_read_views.sql) and its grants are re-asserted.
-- Contract: plans/261211-1648-kudo-detail-screen/integration-contract.md § 3. Tests: kudos_images_and_bucket.test.sql
-- (SC-014), kudos_feed_anonymity.test.sql (SC-015), kudos_views_privacy.test.sql (frozen column list).
--
-- Deploy order: an older app build cannot decode a masked anonymous kudos_feed row (sender_id and sender_name are NULL
-- there), so on any shared database the app that handles it must ship before, or together with, this migration.
--
-- Down path (no down migration is shipped; run by hand, then delete this version from
-- supabase_migrations.schema_migrations and drop ./seed_kudos_detail.sql and the kudos-images bucket block from
-- config.jsonc):
--   create or replace view public.kudos_feed ... is refused (columns cannot be dropped): drop view public.kudos_feed,
--     recreate it from 20261209201000_create_kudos_read_views.sql § 1 with its comment and grants (§ 6);
--   drop policy kudos_images_objects_select_authenticated on storage.objects;
--   delete the bucket's objects through the Storage API, then delete from storage.buckets where id = 'kudos-images';
--   drop table public.kudos_images;
--   alter table public.kudos drop constraint kudos_anonymous_name_valid, drop column anonymous_name,
--     drop column is_anonymous;

-- 1. kudos: anonymity.
alter table public.kudos
  add column is_anonymous boolean not null default false,
  add column anonymous_name text,
  add constraint kudos_anonymous_name_valid check (
    not is_anonymous
    or (anonymous_name is not null and anonymous_name ~ '\S' and char_length(anonymous_name) <= 50)
  );

comment on column public.kudos.is_anonymous is
  'The sender chose to stay anonymous (F005 FR-009): kudos_feed returns no sender column for this Kudos.';
comment on column public.kudos.anonymous_name is
  'Name shown instead of the sender when is_anonymous (non-blank, at most 50 characters); kudos_feed returns it only then.';

-- 2. kudos_images. The PK leads with kudos_id, so it serves the FK, the cascade and the per-Kudos read.
create table public.kudos_images (
  kudos_id     uuid not null references public.kudos (id) on delete cascade,
  position     smallint not null constraint kudos_images_position_1_to_5 check (position between 1 and 5),
  storage_path text not null constraint kudos_images_storage_path_not_blank check (storage_path ~ '\S'),
  primary key (kudos_id, position)
);

comment on table public.kudos_images is
  'Up to five ordered images of a Kudos (F005 FR-010); storage_path = <kudos_id>/<position>.<ext> in bucket kudos-images. Read-only for authenticated.';

alter table public.kudos_images enable row level security;

create policy kudos_images_select_authenticated on public.kudos_images
  for select
  to authenticated
  using (true);

-- Supabase's default privileges grant ALL on every new public table to the API roles: revoke, then SELECT back for
-- authenticated only. anon fails with 42501 before RLS is consulted; every API write fails the same way.
revoke all on table public.kudos_images from anon, authenticated;
grant select on table public.kudos_images to authenticated;

-- 3. Private bucket and its read policy.
insert into storage.buckets (id, name, public, allowed_mime_types)
values ('kudos-images', 'kudos-images', false, array['image/jpeg', 'image/png'])
on conflict (id) do update
  set public = false, allowed_mime_types = excluded.allowed_mime_types;

create policy kudos_images_objects_select_authenticated on storage.objects
  for select
  to authenticated
  using (bucket_id = 'kudos-images');

-- 4. kudos_feed: same 19 columns in the same order and types, sender side masked when anonymous, two columns appended.
create or replace view public.kudos_feed with (security_invoker = false) as
select k.id,
       case when k.is_anonymous then null else k.sender_id end         as sender_id,
       k.receiver_id,
       k.title,
       k.content,
       k.created_at,
       case when k.is_anonymous then null else s.full_name end         as sender_name,
       r.full_name                                                     as receiver_name,
       case when k.is_anonymous then null else s.department_code end   as sender_department,
       r.department_code                                               as receiver_department,
       case when k.is_anonymous then null else s.title_badge end       as sender_title_badge,
       r.title_badge                                                   as receiver_title_badge,
       case when k.is_anonymous then null
            else (select count(*) from public.kudos x where x.receiver_id = k.sender_id)::int end as sender_kudos_received,
       (select count(*) from public.kudos x where x.receiver_id = k.receiver_id)::int            as receiver_kudos_received,
       coalesce((select array_agg(h.id order by h.name, h.id)
                   from public.kudos_hashtags kh join public.hashtags h on h.id = kh.hashtag_id
                  where kh.kudos_id = k.id), '{}'::uuid[]) as hashtag_ids,
       coalesce((select jsonb_agg(jsonb_build_object('id', h.id, 'name', h.name) order by h.name, h.id)
                   from public.kudos_hashtags kh join public.hashtags h on h.id = kh.hashtag_id
                  where kh.kudos_id = k.id), '[]'::jsonb) as hashtags,
       (select count(*) from public.kudos_hearts hh where hh.kudos_id = k.id)::int as hearts_count,
       exists (select 1 from public.kudos_hearts hh
                where hh.kudos_id = k.id and hh.user_id = (select auth.uid())) as hearted_by_me,
       coalesce(lower(s.email) = (select lower(nullif(auth.jwt() ->> 'email', ''))), false) as sent_by_me,
       k.is_anonymous,
       case when k.is_anonymous then k.anonymous_name end              as anonymous_name
  from public.kudos k
  join public.sunners s on s.id = k.sender_id
  join public.sunners r on r.id = k.receiver_id;

comment on view public.kudos_feed is
  'Kudos cards (F005/F006), owner rights: no email, no user_id; hearts as hearts_count + the caller''s hearted_by_me / sent_by_me; sender_* NULL when is_anonymous (anonymous_name instead).';

revoke all on table public.kudos_feed from anon, authenticated;
grant select on table public.kudos_feed to authenticated;
