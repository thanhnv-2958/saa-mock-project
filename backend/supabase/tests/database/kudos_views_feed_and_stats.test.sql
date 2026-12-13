-- F005_KudosBoard · A5, A8, A11, A13, A16 (BR-001..BR-003, BR-006..BR-008), SC-002, SC-005 + F006_KudosHeart BR-005,
-- BR-006, US007: what the five read views return, queried the way the app does (PostgREST order + nullslast, `cs` on
-- hashtag_ids, `eq` on receiver_department, client-side LIMIT). Highlight ranks by people who hearted (not weight),
-- "Số tim bạn nhận được" sums weights, is_special_day follows the heart trigger's Asia/Ho_Chi_Minh rule.
-- Privacy and contract: kudos_views_privacy.test.sql. Needs the seed rows: run `supabase db reset && supabase test db`.
begin;
create extension if not exists pgtap with schema extensions;

select plan(25);

-- ── Expected values from the base tables (owner); today is ordinary ──
delete from public.special_days where day = (now() at time zone 'Asia/Ho_Chi_Minh')::date;
select set_config('kudos_test.dedicated', md5('kudos-seed:hashtag:Dedicated')::uuid::text, true);
select set_config('kudos_test.n_dedicated', (select count(*) from public.kudos_hashtags
  where hashtag_id = current_setting('kudos_test.dedicated')::uuid)::text, true);
select set_config('kudos_test.n_dedicated_cevc2', (select count(*) from public.kudos_hashtags kh
  join public.kudos k on k.id = kh.kudos_id join public.sunners r on r.id = k.receiver_id
  where kh.hashtag_id = current_setting('kudos_test.dedicated')::uuid and r.department_code = 'CEVC2')::text, true);
select set_config('kudos_test.' || v.seed_key || '_sent', (select count(*) from public.kudos k where k.sender_id = s.id)::text, true),
       set_config('kudos_test.' || v.seed_key || '_hearts', (select coalesce(sum(h.weight), 0) from public.kudos_hearts h
         join public.kudos k on k.id = h.kudos_id where k.sender_id = s.id)::text, true)
  from (values ('xuan'), ('linh')) v (seed_key) join public.sunners s on s.id = md5('kudos-seed:sunner:' || v.seed_key)::uuid;
select set_config('kudos_test.k_linh', (select k.id::text from public.kudos k
  where k.sender_id = md5('kudos-seed:sunner:linh')::uuid and not exists (select 1 from public.kudos_hearts h where h.kudos_id = k.id)
  order by k.created_at desc, k.id limit 1), true);

-- ── Feed rows against the base tables (owner) ──
select results_eq($$ select count(*)::int, count(distinct id)::int from public.kudos_feed $$, $$ values (388, 388) $$,
  'kudos_feed: one row per kudos (388), so a HEAD count=exact is the Spotlight total');
-- An anonymous kudos (FR-291) shows no sender: its sender_* columns are expected NULL, every other row unchanged.
select is_empty($$ select f.id from public.kudos_feed f join public.kudos k on k.id = f.id
    join public.sunners s on s.id = k.sender_id join public.sunners r on r.id = k.receiver_id
   where (f.sender_id, f.receiver_id, f.title, f.content, f.created_at, f.sender_name, f.receiver_name, f.sender_department,
          f.receiver_department, f.sender_title_badge, f.receiver_title_badge)
         is distinct from (case when k.is_anonymous then null else k.sender_id end, k.receiver_id, k.title, k.content,
          k.created_at, case when k.is_anonymous then null else s.full_name end, r.full_name,
          case when k.is_anonymous then null else s.department_code end, r.department_code,
          case when k.is_anonymous then null else s.title_badge end, r.title_badge) $$,
  'every feed row carries its kudos'' text and time, and each side''s own name, department and badge (sender NULL when anonymous)');
select is_empty($$ select f.id from public.kudos_feed f join public.kudos k on k.id = f.id
   where f.hearts_count is distinct from (select count(*)::int from public.kudos_hearts h where h.kudos_id = f.id)
      or f.sender_kudos_received is distinct from
         (case when k.is_anonymous then null else (select count(*)::int from public.kudos x where x.receiver_id = k.sender_id) end)
      or f.receiver_kudos_received is distinct from (select count(*)::int from public.kudos x where x.receiver_id = f.receiver_id) $$,
  'hearts_count = heart rows (BR-006), *_kudos_received = kudos that side received; null only for an anonymous sender');
select results_eq($$ select count(*)::int from public.kudos_feed where hashtags = '[]'::jsonb and hashtag_ids = '{}'::uuid[] $$,
  $$ values (69) $$, 'the 69 untagged seed kudos read [] and {} (never null)');
select results_eq($$ select hashtags from public.kudos_feed where id = md5('kudos-seed:kudos:1')::uuid $$,
  $$ select jsonb_agg(jsonb_build_object('id', md5('kudos-seed:hashtag:' || n)::uuid, 'name', n) order by o)
       from unnest(array['Dedicated', 'High-perorming', 'Inspring']) with ordinality t (n, o) $$,
  'hashtags is [{id,name}] ordered by name (newest seed kudos: Dedicated, High-perorming, Inspring)');
select is_empty($$ select f.id from public.kudos_feed f
   where f.hashtag_ids is distinct from array(select (e.v ->> 'id')::uuid from jsonb_array_elements(f.hashtags) with ordinality e (v, i) order by e.i)
      or array(select e ->> 'name' from jsonb_array_elements(f.hashtags) e)
         is distinct from array(select e ->> 'name' from jsonb_array_elements(f.hashtags) e order by e ->> 'name') $$,
  'on every row hashtags is sorted by name and hashtag_ids lists the same ids in the same order');
select is_empty($$ select s.receiver_id from public.kudos_spotlight_receivers s
   where s.last_kudos_at is distinct from (select max(k.created_at) from public.kudos k where k.receiver_id = s.receiver_id)
      or s.kudos_count is distinct from (select count(*)::int from public.kudos k where k.receiver_id = s.receiver_id) $$,
  'Spotlight: kudos_count and last_kudos_at of each receiver match the kudos table');
select is((select is_special_day from public.kudos_my_stats), public.kudos_heart_weight_for(now()) = 2,
  'is_special_day = the trigger''s rule (kudos_heart_weight_for(now()) = 2) on an ordinary day');

-- ── As a client (xuan, JWT email in mixed case): the PostgREST requests of phase 05 ──
set local role authenticated;
select set_config('request.jwt.claims', json_build_object('sub', md5('kudos-seed:user:xuan')::uuid, 'role', 'authenticated',
  'email', 'Huynh.Duong.XUAN@Example.Invalid')::text, true);
select results_eq($$ select id, hearts_count from public.kudos_feed
    order by hearts_count desc nulls last, created_at desc nulls last, id asc nulls last limit 6 $$,
  $$ select md5('kudos-seed:kudos:' || n)::uuid, c from unnest(array[5, 12, 2, 30, 9, 17], array[8, 6, 5, 4, 3, 3])
       with ordinality t (n, c, o) order by o $$,
  'Highlight order (hearts desc, newer, id): seed top 5 by count; the 3-3 tie puts the newer n9 before n17');
select results_eq($$ select id from public.kudos_feed order by created_at desc nulls last, id asc nulls last limit 3 $$,
  $$ values (md5('kudos-seed:kudos:1')::uuid), (md5('kudos-seed:kudos:2')::uuid), (md5('kudos-seed:kudos:3')::uuid) $$,
  'All Kudos order (created_at desc, id): the 3 newest');
select is((select count(*)::int from public.kudos_feed where hashtag_ids @> array[current_setting('kudos_test.dedicated')::uuid]),
  current_setting('kudos_test.n_dedicated')::int, 'cs filter (hashtag_ids @> {Dedicated}) returns every Dedicated kudos');
select is_empty($$ select id from public.kudos_feed where hashtag_ids @> array[md5('kudos-seed:hashtag:WASSHOI')::uuid] $$,
  'cs filter on an unused hashtag (WASSHOI) returns no row');
select results_eq($$ select receiver_name, count(*)::int from public.kudos_feed where receiver_department = 'CEVC2'
    group by receiver_name order by receiver_name $$,
  $$ values ('Dương thúy An'::text, 20), ('Nguyễn Hoàng Linh'::text, 9) $$,
  'eq filter on receiver_department (CEVC2) returns the kudos of its two receivers only');
select is((select count(*)::int from public.kudos_feed where hashtag_ids @> array[current_setting('kudos_test.dedicated')::uuid]
    and receiver_department = 'CEVC2'), current_setting('kudos_test.n_dedicated_cevc2')::int,
  'hashtag and department filters combine with AND (BR-003)');
select results_eq($$ select count(*)::int, count(distinct receiver_id)::int, sum(kudos_count)::int from public.kudos_spotlight_receivers $$,
  $$ values (9, 9, 388) $$, 'kudos_spotlight_receivers: one row per receiver, counts add up to 388');
select results_eq($$ select receiver_name, kudos_count, last_kudos_at from public.kudos_spotlight_receivers
    order by last_kudos_at desc nulls last limit 1 $$,
  $$ values ('Nguyễn Bá Chức'::text, 61, timestamptz '2025-10-30 20:30:00+07') $$,
  'Spotlight receivers by last_kudos_at desc: Nguyễn Bá Chức first');
select results_eq($$ select created_at, receiver_name from public.kudos_feed order by created_at desc nulls last limit 1 $$,
  $$ values (timestamptz '2025-10-30 20:30:00+07', 'Nguyễn Bá Chức'::text) $$, 'Spotlight latest line: newest kudos and its receiver');
select results_eq($$ select count(*)::int, count(opened_at)::int from public.kudos_recent_gifts $$, $$ values (12, 12) $$,
  'kudos_recent_gifts: opened boxes only (12 of 18)');
select results_eq($$ select sunner_name, opened_at, gift_name_vn, gift_name_en, gift_name_ja from public.kudos_recent_gifts
    order by opened_at desc nulls last limit 2 $$,
  $$ values ('Huỳnh Dương Xuân'::text, timestamptz '2025-10-30 18:00:00+07', 'Nhận được 1 áo phông SAA'::text,
             'Received 1 SAA T-shirt'::text, 'SAA Tシャツを1枚獲得'::text),
            ('Huỳnh Dương Xuân Nhật'::text, timestamptz '2025-10-30 15:30:00+07', 'Nhận được 1 áo phông SAA'::text,
             'Received 1 SAA T-shirt'::text, 'SAA Tシャツを1枚獲得'::text) $$,
  'gifts newest first, with the opener''s name and the three gift names');
select bag_eq($$ select department_code from public.kudos_filter_departments $$,
  $$ values ('CECV10'::text), ('CEVC1'), ('CEVC2'), ('CEVC3'), ('CEVC4'), ('OPD'), ('Infra') $$,
  'kudos_filter_departments: each of the 7 sunner departments exactly once');
select results_eq($$ select * from public.kudos_my_stats $$,
  $$ values (70, current_setting('kudos_test.xuan_sent')::int, current_setting('kudos_test.xuan_hearts')::int, 2, 0, false) $$,
  'xuan (email matched ignoring case): received 70, sent, Σweight on sent kudos, 2 boxes opened, 0 unopened');
select set_config('request.jwt.claims', json_build_object('sub', md5('kudos-seed:user:linh')::uuid, 'role', 'authenticated',
  'email', 'nguyen.hoang.linh@example.invalid')::text, true);
select results_eq($$ select * from public.kudos_my_stats $$,
  $$ values (9, current_setting('kudos_test.linh_sent')::int, current_setting('kudos_test.linh_hearts')::int, 1, 1, false) $$,
  'linh: the one row holds linh''s own numbers, not xuan''s (the caller decides the row)');

-- ── US007: hearts 1 (ordinary day) + 2 (special day) on a kudos linh sent add 3; the card counts 2 people ──
reset role;
select set_config('request.jwt.claims', '', true);
insert into public.kudos_hearts (kudos_id, user_id) values (current_setting('kudos_test.k_linh')::uuid, md5('kudos-seed:user:xuan')::uuid);
insert into public.special_days (day) values ((now() at time zone 'Asia/Ho_Chi_Minh')::date);
insert into public.kudos_hearts (kudos_id, user_id) values (current_setting('kudos_test.k_linh')::uuid, md5('kudos-seed:user:hiep')::uuid);
select is((select is_special_day from public.kudos_my_stats), public.kudos_heart_weight_for(now()) = 2,
  'is_special_day = the trigger''s rule on a special day too');
set local role authenticated;
select set_config('request.jwt.claims', json_build_object('sub', md5('kudos-seed:user:linh')::uuid, 'role', 'authenticated',
  'email', 'nguyen.hoang.linh@example.invalid')::text, true);
select results_eq($$ select hearts_received, is_special_day from public.kudos_my_stats $$,
  $$ values (current_setting('kudos_test.linh_hearts')::int + 3, true) $$,
  'Số tim bạn nhận được grows by 1 + 2 = 3 (BR-005) and today (Asia/Ho_Chi_Minh) is special');
select results_eq($$ select hearts_count from public.kudos_feed where id = current_setting('kudos_test.k_linh')::uuid $$,
  $$ values (2) $$, 'hearts_count counts people (2), not weight (3): the Highlight rank ignores x2 (BR-006)');

select * from finish();
rollback;
