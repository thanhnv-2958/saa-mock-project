-- Kudos E2E fixture (phase 11), applied by run-e2e-on-device.sh on the LOCAL Supabase before the suite and undone by
-- kudos-e2e-cleanup.sql on every exit. Run with: psql -v ON_ERROR_STOP=1 -v e2e_email=<account> -v e2e_day=<ICT date>.
-- The account arrives at run time only: it is never written into this file, a selector or a log.
set client_min_messages = warning;

-- 1. The E2E account becomes the sunner Huỳnh Dương Xuân Nhật (the sender of the newest kudos, seed n=1). The app finds
--    the signed-in sunner by lower(email), so that account's sent kudos show a disabled heart and its stats are non-zero.
update public.sunners
   set email = lower(:'e2e_email')
 where id = md5('kudos-seed:sunner:xuan_nhat')::uuid;

-- 2. Today (Asia/Ho_Chi_Minh, computed by the script) becomes a special day: hearts weigh 2 and the x2 badge shows.
--    A day the fixture inserts itself is noted in e2e_fixture.kudos_special_days (one statement, so never one without
--    the other); a day that was already special (seed, admin) is not noted, and the cleanup deletes noted days only.
--    The note lives in its own schema, outside the API schemas, and the cleanup drops it.
create schema if not exists e2e_fixture;
create table if not exists e2e_fixture.kudos_special_days (day date primary key);

with inserted as (
  insert into public.special_days (day) values (:'e2e_day'::date)
  on conflict (day) do nothing
  returning day
)
insert into e2e_fixture.kudos_special_days (day)
select day from inserted
on conflict (day) do nothing;
