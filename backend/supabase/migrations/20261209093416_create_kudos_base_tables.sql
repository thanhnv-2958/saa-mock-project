-- F005_KudosBoard (Kudos screen): the five base tables behind the Kudos board, created EMPTY. Rows come only from
-- supabase/seed_kudos.sql (loaded by `supabase db reset` after seed.sql), so there is no migration/seed parity to keep.
--   FR-001  sunners, kudos, hashtags, kudos_hashtags (many-to-many), secret_boxes; the read views come in a later
--           migration (phase 04), kudos_hearts / special_days belong to F006 (phase 03)
--   FR-002  sunners: full name, department code, title badge (seed text, nullable, not translated), email (unique
--           ignoring case; server-side only, never returned to the app), avatar_url (not used yet)
--   FR-003  kudos: one sender, one receiver, optional title, content, created_at, 0..n hashtags
--   FR-004  secret_boxes: one sunner, opened_at (null = unopened), gift name VN required, EN/JA nullable (app falls
--           back to VN); read-only seed, the app never creates or opens a box
--   FR-007  non-blank full_name, department_code, content, hashtags.name, gift_name_vn (at least one non-whitespace
--           character); unique lower(email); sender_id <> receiver_id; every row violating them is rejected
--   FR-601 / FR-603 / BR-011  reads are signed-in only and go through owner-rights views: sunners, kudos,
--           kudos_hashtags and secret_boxes are CLOSED to the API roles (RLS on, no policy, no grant), so
--           sunners.email and the raw rows never reach a client. hashtags is not personal data: authenticated may
--           SELECT it (policy using (true)); anon gets nothing anywhere.
-- DDL frozen in plans/261209-1000-kudos-screen/integration-contract.md § 3; phases 03 (kudos_hearts FK to kudos) and
-- 04 (views) build on these names and columns.
--
-- Down path (no down migration is shipped; run by hand AFTER the phase 03/04 migrations are rolled back, since
-- kudos_hearts references kudos and the views read these tables; then delete this version from
-- supabase_migrations.schema_migrations and drop ./seed_kudos.sql from config.jsonc sql_paths). Reverse FK order:
--   drop table public.kudos_hashtags;
--   drop table public.secret_boxes;
--   drop table public.kudos;
--   drop table public.hashtags;
--   drop table public.sunners;

-- 1. Tables. Every FK is on delete cascade: a kudos, hashtag link or box means nothing without its owner row, and no
--    API path deletes anything (content changes only through seed or a migration).
create table public.sunners (
  id              uuid primary key default gen_random_uuid(),
  full_name       text not null constraint sunners_full_name_not_blank check (full_name ~ '\S'),
  department_code text not null constraint sunners_department_code_not_blank check (department_code ~ '\S'),
  title_badge     text,
  email           text not null,
  avatar_url      text
);

-- Unique ignoring case: the signed-in account matches a sunner by lower(JWT email) = lower(sunners.email) (A11).
create unique index sunners_email_lower_key on public.sunners (lower(email));

create table public.hashtags (
  id   uuid primary key default gen_random_uuid(),
  name text not null constraint hashtags_name_key unique constraint hashtags_name_not_blank check (name ~ '\S')
);

create table public.kudos (
  id          uuid primary key default gen_random_uuid(),
  sender_id   uuid not null references public.sunners (id) on delete cascade,
  receiver_id uuid not null references public.sunners (id) on delete cascade,
  title       text,
  content     text not null constraint kudos_content_not_blank check (content ~ '\S'),
  created_at  timestamptz not null default now(),
  constraint kudos_sender_is_not_receiver check (sender_id <> receiver_id)
);

-- The PK leads with kudos_id, so it serves that FK and the per-kudos hashtag lookup; hashtag_id gets its own index.
create table public.kudos_hashtags (
  kudos_id   uuid not null references public.kudos (id) on delete cascade,
  hashtag_id uuid not null references public.hashtags (id) on delete cascade,
  primary key (kudos_id, hashtag_id)
);

create table public.secret_boxes (
  id           uuid primary key default gen_random_uuid(),
  sunner_id    uuid not null references public.sunners (id) on delete cascade,
  opened_at    timestamptz,
  gift_name_vn text not null constraint secret_boxes_gift_name_vn_not_blank check (gift_name_vn ~ '\S'),
  gift_name_en text,
  gift_name_ja text
);

-- 2. Indexes on the FK columns Postgres does not index by itself: the phase-04 views join and count by them
--    (received / sent per sunner, hashtag filter, boxes per sunner) and the cascades look rows up through them.
create index kudos_sender_id_idx on public.kudos (sender_id);
create index kudos_receiver_id_idx on public.kudos (receiver_id);
create index kudos_hashtags_hashtag_id_idx on public.kudos_hashtags (hashtag_id);
create index secret_boxes_sunner_id_idx on public.secret_boxes (sunner_id);

comment on table public.sunners is
  'Kudos senders and receivers (F005). Closed to API roles: email is server-side only; clients read names through the Kudos views.';
comment on table public.kudos is
  'One kudos from one sunner to another (F005). Closed to API roles; clients read it through the kudos_feed view.';
comment on table public.hashtags is
  'Hashtags for kudos cards and the Hashtag filter (F005). Readable by authenticated, nothing for anon, no API writes.';
comment on table public.kudos_hashtags is
  'Many-to-many link between kudos and hashtags (F005). Closed to API roles; exposed as kudos_feed.hashtag_ids / hashtags.';
comment on table public.secret_boxes is
  'Seeded Secret Boxes per sunner (F005); opened_at null = unopened. Closed to API roles; clients read counts and gifts through views.';

-- 3. Layer 1: RLS on all five. Only hashtags gets a policy; the other four have none, so even a stray grant would
--    return 0 rows.
alter table public.sunners enable row level security;
alter table public.hashtags enable row level security;
alter table public.kudos enable row level security;
alter table public.kudos_hashtags enable row level security;
alter table public.secret_boxes enable row level security;

create policy hashtags_select_authenticated on public.hashtags
  for select
  to authenticated
  using (true);

-- Layer 2: table grants. Supabase's default privileges grant ALL on every new public table to anon and
-- authenticated, so revoke explicitly; hashtags alone gets SELECT back, for authenticated only. Every other API
-- access fails with 42501 "permission denied" before RLS is consulted.
revoke all on table public.sunners, public.hashtags, public.kudos, public.kudos_hashtags, public.secret_boxes
  from anon, authenticated;
grant select on table public.hashtags to authenticated;
