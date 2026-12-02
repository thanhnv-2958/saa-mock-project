-- F004_AwardCatalog: the award categories listed on Home, ordered by sort_order. Read-only for
-- signed-in users. Content rows live in supabase/seed.sql. Award count and value are not stored (FR-003).
-- Text columns: `_vn` NOT NULL (fallback language), `_en` / `_ja` nullable (app falls back to VN).
-- image_key is resolved to a drawable bundled in the app (`award_<image_key>`); unknown keys fall back
-- to the generic award background on the app side.

create table public.awards (
  id             uuid primary key default gen_random_uuid(),
  sort_order     integer not null unique,
  image_key      text not null,
  name_vn        text not null,
  name_en        text,
  name_ja        text,
  description_vn text not null,
  description_en text,
  description_ja text
);

comment on table public.awards is
  'SAA 2025 award categories shown on Home (F004). Read-only for authenticated, 0 rows for anon.';

-- Layer 1: RLS with a single read policy. No INSERT/UPDATE/DELETE policy exists, and anon has no policy
-- at all, so anon SELECT returns 0 rows rather than an error.
alter table public.awards enable row level security;

create policy awards_select_authenticated on public.awards
  for select
  to authenticated
  using (true);

-- Layer 2: table grants. Supabase grants ALL on public tables to the API roles by default; keep SELECT
-- only, so writes fail with "permission denied" before RLS is even consulted.
revoke all on table public.awards from anon, authenticated;
grant select on table public.awards to anon, authenticated;
