-- F006_KudosHeart (Kudos screen): hearts on kudos and the special days that double them. kudos_hearts is the app's
-- first client-writable table and its first per-user (row owner) policy, so every rule lives here: the app sends only
-- kudos_id. Rows of special_days come from supabase/seed_kudos.sql (one fixed past sample day) or an admin.
--   FR-001 / FR-002 / BR-001  kudos_hearts(kudos_id, user_id default auth.uid(), weight, created_at); one heart per
--           user per kudos (PK: a second heart fails 23505); special_days(day), a day in Asia/Ho_Chi_Minh
--   FR-003 / BR-003 / ALG-001  weight = 2 when the Asia/Ho_Chi_Minh day of the insert is in special_days, else 1,
--           worked out again on every insert, so a re-heart after an un-heart takes the new day's weight (BR-004)
--   FR-004 / FR-603  the client never decides weight (overwritten), created_at (pinned to now(), so the stored day
--           is the day the weight came from) or user_id (RLS with check user_id = auth.uid(); BEFORE triggers run
--           before that check, so a spoofed user_id passes the trigger, which never reads it, and is refused 42501).
--           No UPDATE policy and no UPDATE grant: a stored weight cannot be changed.
--   FR-602 / BR-002  the sender of a kudos cannot heart it: lower(sender email) = lower(top-level JWT `email`) ->
--           P0001 'cannot heart own kudos'. Never user_metadata (the user can edit it). No email claim, or no sunner
--           with that email = not the sender, and the heart is recorded under auth.uid() (spec edge case).
--   FR-601 / BR-007  authenticated reads, inserts and deletes its OWN heart rows only, so who hearted what never
--           leaves the database (counts come from the phase-04 owner-rights views); special_days is closed (RLS on,
--           no policy, no grant); anon gets nothing; neither function is callable through the API.
-- DDL frozen in plans/261209-1000-kudos-screen/integration-contract.md § 3 (03 part); phase 04 counts these rows.
--
-- Down path (no down migration is shipped; run by hand after phase 04's views are dropped, then delete this version
-- from supabase_migrations.schema_migrations and the F006 block at the end of ./seed_kudos.sql):
--   drop table public.kudos_hearts;            -- takes the trigger with it
--   drop function public.kudos_hearts_before_insert();
--   drop function public.kudos_heart_weight_for(timestamptz);
--   drop table public.special_days;

-- 1. Tables.
create table public.special_days (
  day date primary key
);

-- kudos_id: a heart means nothing without its kudos (no API path deletes kudos). user_id: hearts go with the account.
-- weight has no default on purpose: only the trigger sets it, and an insert that bypasses it fails the NOT NULL.
create table public.kudos_hearts (
  kudos_id   uuid not null references public.kudos (id) on delete cascade,
  user_id    uuid not null default auth.uid() references auth.users (id) on delete cascade,
  weight     smallint not null constraint kudos_hearts_weight_is_1_or_2 check (weight in (1, 2)),
  created_at timestamptz not null default now(),
  primary key (kudos_id, user_id)
);

-- The PK leads with kudos_id (per-kudos counts in phase 04); user_id needs its own index for the RLS filter and the
-- auth.users cascade.
create index kudos_hearts_user_id_idx on public.kudos_hearts (user_id);

comment on table public.special_days is
  'Days (Asia/Ho_Chi_Minh) on which a heart weighs 2 (F006). Seed/admin only; closed to API roles.';
comment on table public.kudos_hearts is
  'One heart per user per kudos (F006). Own rows only for authenticated; weight and created_at set by the trigger.';

-- 2. Weight of a heart given at `ts`: 2 when the Asia/Ho_Chi_Minh day of `ts` is a special day, else 1 (ALG-001).
--    Split out of the trigger so the midnight boundary is testable (pgTAP cannot move now()). Invoker rights: it is
--    only ever called by the definer trigger and the owner-rights views, and no API role may EXECUTE it.
create function public.kudos_heart_weight_for(ts timestamptz)
returns smallint
language sql
stable
set search_path = ''
as $$
  select case
           when exists (select 1 from public.special_days d where d.day = (ts at time zone 'Asia/Ho_Chi_Minh')::date)
           then 2
           else 1
         end::smallint
$$;

-- 3. BEFORE INSERT trigger. SECURITY DEFINER because authenticated cannot read kudos, sunners or special_days (they
--    stay closed so sunners.email never reaches a client); search_path '' and fully qualified names so a caller's
--    objects can never stand in for ours.
create function public.kudos_hearts_before_insert()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  caller_email text := lower(nullif(auth.jwt() ->> 'email', ''));
begin
  if caller_email is not null and exists (
    select 1
      from public.kudos k
      join public.sunners s on s.id = k.sender_id
     where k.id = new.kudos_id
       and lower(s.email) = caller_email
  ) then
    raise exception using errcode = 'P0001', message = 'cannot heart own kudos';
  end if;

  new.created_at := now();
  new.weight := public.kudos_heart_weight_for(new.created_at);
  return new;
end;
$$;

create trigger kudos_hearts_before_insert
  before insert on public.kudos_hearts
  for each row execute function public.kudos_hearts_before_insert();

-- 4. Layer 1: RLS. kudos_hearts: own rows only, for SELECT, INSERT and DELETE; no UPDATE policy. special_days: none.
alter table public.special_days enable row level security;
alter table public.kudos_hearts enable row level security;

create policy kudos_hearts_select_own on public.kudos_hearts
  for select
  to authenticated
  using (user_id = (select auth.uid()));

create policy kudos_hearts_insert_own on public.kudos_hearts
  for insert
  to authenticated
  with check (user_id = (select auth.uid()));

create policy kudos_hearts_delete_own on public.kudos_hearts
  for delete
  to authenticated
  using (user_id = (select auth.uid()));

-- Layer 2: grants. Supabase's default privileges give anon and authenticated ALL on new tables and EXECUTE on new
-- functions (PUBLIC also has EXECUTE by default), so revoke explicitly. A trigger function needs no EXECUTE grant to
-- fire; the trigger reaches kudos_heart_weight_for with its owner's rights.
revoke all on table public.kudos_hearts, public.special_days from anon, authenticated;
grant select, insert, delete on table public.kudos_hearts to authenticated;
revoke execute on function public.kudos_heart_weight_for(timestamptz), public.kudos_hearts_before_insert()
  from public, anon, authenticated;
