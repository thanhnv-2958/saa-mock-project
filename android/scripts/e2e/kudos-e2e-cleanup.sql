-- Kudos E2E cleanup (phase 11): the inverse of kudos-e2e-fixture.sql, plus the E2E account's own hearts. Runs from the
-- script's EXIT trap, also after a fixture that failed half-way, so it must stay idempotent. Arguments as in the
-- fixture: -v e2e_email=<account> -v e2e_day=<ICT date> (the day is not needed here: the fixture's note says it).
-- The seeded email of the linked sunner is written here as the seed has it (@example.invalid, never a real account).
set client_min_messages = warning;

delete from public.kudos_hearts
 where user_id in (select u.id from auth.users u where lower(u.email) = lower(:'e2e_email'));

update public.sunners
   set email = 'huynh.duong.xuan.nhat@example.invalid'
 where id = md5('kudos-seed:sunner:xuan_nhat')::uuid;

-- Only the special days the fixture inserted itself (its note, also from an earlier run that never got cleaned up);
-- a day that was special before the run stays. No note (the fixture failed before writing it): nothing to delete.
do $$
begin
  if to_regclass('e2e_fixture.kudos_special_days') is not null then
    delete from public.special_days d
     using e2e_fixture.kudos_special_days n
     where d.day = n.day;
  end if;
end
$$;

drop schema if exists e2e_fixture cascade;
