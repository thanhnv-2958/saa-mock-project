-- F003_HomeEventOverview: the single SAA 2025 event row behind the Home hero (countdown, date, venue,
-- livestream note). Read-only for signed-in users. Content rows live in supabase/seed.sql.
-- Text columns: `_vn` NOT NULL (fallback language), `_en` / `_ja` nullable (app falls back to VN).

create table public.event (
  id                 uuid primary key default gen_random_uuid(),
  start_time         timestamptz not null,
  venue_vn           text not null,
  venue_en           text,
  venue_ja           text,
  livestream_note_vn text not null,
  livestream_note_en text,
  livestream_note_ja text
);

comment on table public.event is
  'SAA 2025 event shown on Home (F003). Exactly one row; read-only for authenticated, 0 rows for anon.';

-- BR-005: at most one row. Every row indexes the same constant, so a second row is a unique violation.
create unique index event_single_row on public.event ((true));

-- Layer 1: RLS with a single read policy. No INSERT/UPDATE/DELETE policy exists, and anon has no policy
-- at all, so anon SELECT returns 0 rows rather than an error.
alter table public.event enable row level security;

create policy event_select_authenticated on public.event
  for select
  to authenticated
  using (true);

-- Layer 2: table grants. Supabase grants ALL on public tables to the API roles by default; keep SELECT
-- only, so writes fail with "permission denied" before RLS is even consulted.
revoke all on table public.event from anon, authenticated;
grant select on table public.event to anon, authenticated;
