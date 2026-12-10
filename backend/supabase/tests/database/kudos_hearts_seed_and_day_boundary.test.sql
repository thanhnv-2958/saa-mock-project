-- F006_KudosHeart · A0, A5 (FR-002, FR-003, BR-002, BR-003, BR-006, ALG-001), SC-008: the heart seed behind the
-- Highlight ranking (heart count desc, then newer kudos, then id), the fixed sample special day, the midnight
-- boundary of the Asia/Ho_Chi_Minh day that decides a heart's weight, and the kudos -> hearts cascade.
-- Rules, RLS and the trigger: kudos_hearts_rls.test.sql. Needs the seed rows: run `supabase db reset && supabase test db`.
begin;
create extension if not exists pgtap with schema extensions;

select plan(12);

-- ── Seed (FR-002): one past special day, one auth account per sunner, 29 hearts in a visible Highlight order ──
select results_eq($$ select day from public.special_days $$, $$ values (date '2025-10-30') $$,
  'seed: one fixed sample special day, in the past (never today)');
select is(
  (select count(*)::int
     from (values ('xuan_nhat'), ('xuan'), ('hiep'), ('an'), ('thuy'), ('trang'), ('quy'), ('chuc'), ('linh')) k (seed_key)
     join auth.users u on u.id = md5('kudos-seed:user:' || k.seed_key)::uuid
     join public.sunners s on s.id = md5('kudos-seed:sunner:' || k.seed_key)::uuid and s.email = u.email
    where u.email like '%@example.invalid' and u.encrypted_password is null), 9,
  'seed: each of the 9 sunners has a fixed-id, password-less @example.invalid auth account (heart givers)');
select is((select count(*)::int from public.kudos_hearts), 29, 'seed: 29 hearts');
select results_eq(
  $$ select k.id, count(*)::int from public.kudos k join public.kudos_hearts h on h.kudos_id = k.id
      group by k.id order by count(*) desc, k.created_at desc, k.id limit 6 $$,
  $$ values (md5('kudos-seed:kudos:5')::uuid, 8), (md5('kudos-seed:kudos:12')::uuid, 6), (md5('kudos-seed:kudos:2')::uuid, 5),
            (md5('kudos-seed:kudos:30')::uuid, 4), (md5('kudos-seed:kudos:9')::uuid, 3), (md5('kudos-seed:kudos:17')::uuid, 3) $$,
  'seed Highlight order (BR-006): top 5 differ in count, and the 3-3 tie at 5/6 puts the newer kudos first');
select is_empty(
  $$ select h.kudos_id from public.kudos_hearts h join public.kudos k on k.id = h.kudos_id
       join public.sunners s on s.id = k.sender_id join auth.users u on u.id = h.user_id
      where lower(u.email) = lower(s.email) $$,
  'seed: no heart comes from the kudos'' own sender (BR-002)');
select is_empty($$ select kudos_id from public.kudos_hearts where weight <> 1 $$, 'seed: every seeded heart weighs 1');

-- ── Midnight boundary (SC-008, ALG-001): 00:00 Asia/Ho_Chi_Minh = 17:00Z the day before ──
insert into public.special_days (day) values (date '2030-01-15');
select is(public.kudos_heart_weight_for('2030-01-14 16:59:59+00'), 1::smallint, '16:59:59Z on the 14th = 23:59:59 ICT 14th: 1');
select is(public.kudos_heart_weight_for('2030-01-14 17:00:00+00'), 2::smallint, '17:00:00Z on the 14th = 00:00 ICT 15th: 2');
select is(public.kudos_heart_weight_for('2030-01-15 16:59:59+00'), 2::smallint, '16:59:59Z on the 15th = 23:59:59 ICT 15th: 2');
select is(public.kudos_heart_weight_for('2030-01-15 17:00:00+00'), 1::smallint, '17:00:00Z on the 15th = 00:00 ICT 16th: 1');
set local time zone 'Pacific/Kiritimati';
select is(public.kudos_heart_weight_for('2030-01-14 17:00:00+00'), 2::smallint, 'the session time zone does not move the day');

-- ── Cascade: deleting a kudos removes its hearts ──
delete from public.kudos where id = md5('kudos-seed:kudos:5')::uuid;
select is_empty($$ select user_id from public.kudos_hearts where kudos_id = md5('kudos-seed:kudos:5')::uuid $$,
  'a deleted kudos takes its hearts with it');

select * from finish();
rollback;
