-- F006_KudosHeart · A0, A2, A3, A5 (FR-001..FR-004, FR-601..FR-603, BR-001..BR-004, BR-007), SC-001..SC-007, SC-012:
-- kudos_hearts (own-row RLS, the app's first client write), special_days (closed) and the BEFORE INSERT trigger
-- (self-heart block, weight by the Asia/Ho_Chi_Minh day). Seed shape + midnight boundary (SC-008):
-- kudos_hearts_seed_and_day_boundary.test.sql. Run `supabase db reset && supabase test db` from backend/.
begin;
create extension if not exists pgtap with schema extensions;

select plan(60);

-- ── Schema (integration-contract.md § 3, 03 part) ──
select has_table('public', 'kudos_hearts', 'public.kudos_hearts exists');
select has_table('public', 'special_days', 'public.special_days exists');
select results_eq(
  $$ select table_name::text collate "default", column_name::text collate "default", data_type::text collate "default",
            is_nullable::text collate "default"
       from information_schema.columns
      where table_schema = 'public' and table_name in ('kudos_hearts', 'special_days')
      order by table_name, ordinal_position $$,
  $$ values ('kudos_hearts', 'kudos_id', 'uuid', 'NO'), ('kudos_hearts', 'user_id', 'uuid', 'NO'),
            ('kudos_hearts', 'weight', 'smallint', 'NO'), ('kudos_hearts', 'created_at', 'timestamp with time zone', 'NO'),
            ('special_days', 'day', 'date', 'NO') $$,
  'kudos_hearts and special_days columns: names, types, nullability exactly as the contract');
select col_is_pk('public', 'kudos_hearts', array['kudos_id', 'user_id'], 'one heart per user per kudos: PK (kudos_id, user_id)');
select col_is_pk('public', 'special_days', 'day', 'special_days.day is the primary key');
select col_default_is('public', 'kudos_hearts', 'user_id', 'auth.uid()', 'kudos_hearts.user_id defaults to auth.uid()');
select col_default_is('public', 'kudos_hearts', 'created_at', 'now()', 'kudos_hearts.created_at defaults to now()');
select col_hasnt_default('public', 'kudos_hearts', 'weight', 'weight has no default: only the trigger sets it');
select results_eq(
  $$ select a.attname::text collate "default", (r.relnamespace::regnamespace::text || '.' || r.relname) collate "default",
            c.confdeltype::text collate "default"
       from pg_constraint c
       join pg_class r on r.oid = c.confrelid
       join pg_attribute a on a.attrelid = c.conrelid and a.attnum = c.conkey[1]
      where c.contype = 'f' and c.conrelid in ('public.kudos_hearts'::regclass, 'public.special_days'::regclass)
      order by 1 $$,
  $$ values ('kudos_id', 'public.kudos', 'c'), ('user_id', 'auth.users', 'c') $$,
  'FKs: kudos_hearts.kudos_id -> kudos, user_id -> auth.users, both on delete cascade; special_days has none');
select has_index('public', 'kudos_hearts', 'kudos_hearts_user_id_idx', 'user_id', 'user_id is indexed (RLS filter, cascade)');

-- ── RLS + grants: own rows only on kudos_hearts, special_days closed, anon nothing (FR-601, BR-007) ──
select results_eq(
  $$ select relname::text collate "default", relrowsecurity from pg_class
      where oid in ('public.kudos_hearts'::regclass, 'public.special_days'::regclass) order by relname $$,
  $$ values ('kudos_hearts', true), ('special_days', true) $$,
  'RLS is enabled on kudos_hearts and special_days');
select policies_are('public', 'kudos_hearts',
  array['kudos_hearts_select_own', 'kudos_hearts_insert_own', 'kudos_hearts_delete_own'], 'three own-row policies, no UPDATE');
select policy_cmd_is('public', 'kudos_hearts', 'kudos_hearts_select_own', 'select', 'select_own covers SELECT');
select policy_cmd_is('public', 'kudos_hearts', 'kudos_hearts_insert_own', 'insert', 'insert_own covers INSERT');
select policy_cmd_is('public', 'kudos_hearts', 'kudos_hearts_delete_own', 'delete', 'delete_own covers DELETE');
select policy_roles_are('public', 'kudos_hearts', 'kudos_hearts_select_own', array['authenticated'], 'select_own: authenticated');
select policy_roles_are('public', 'kudos_hearts', 'kudos_hearts_insert_own', array['authenticated'], 'insert_own: authenticated');
select policy_roles_are('public', 'kudos_hearts', 'kudos_hearts_delete_own', array['authenticated'], 'delete_own: authenticated');
select is_empty($$ select policyname from pg_policies where schemaname = 'public' and tablename = 'special_days' $$,
  'special_days has no policy (closed to clients)');
select table_privs_are('public', 'kudos_hearts', 'anon', array[]::text[], 'anon holds no privilege on kudos_hearts');
select table_privs_are('public', 'kudos_hearts', 'authenticated', array['SELECT', 'INSERT', 'DELETE'],
  'authenticated holds SELECT, INSERT, DELETE on kudos_hearts (no UPDATE)');
select table_privs_are('public', 'special_days', 'anon', array[]::text[], 'anon holds no privilege on special_days');
select table_privs_are('public', 'special_days', 'authenticated', array[]::text[], 'authenticated: none on special_days');

-- ── Trigger + functions: definer trigger, search_path '', no EXECUTE for PUBLIC / anon / authenticated ──
select trigger_is('public', 'kudos_hearts', 'kudos_hearts_before_insert', 'public', 'kudos_hearts_before_insert',
  'trigger kudos_hearts_before_insert runs public.kudos_hearts_before_insert()');
select results_eq(
  $$ select action_timing::text collate "default", event_manipulation::text collate "default",
            action_orientation::text collate "default"
       from information_schema.triggers where event_object_schema = 'public' and event_object_table = 'kudos_hearts' $$,
  $$ values ('BEFORE', 'INSERT', 'ROW') $$, 'the only kudos_hearts trigger is BEFORE INSERT FOR EACH ROW');
select results_eq(
  $$ select proname::text collate "default", prosecdef, provolatile::text collate "default",
            prorettype::regtype::text collate "default", proconfig collate "default"
       from pg_proc where oid in ('public.kudos_hearts_before_insert()'::regprocedure,
                                  'public.kudos_heart_weight_for(timestamptz)'::regprocedure) order by 1 $$,
  $$ values ('kudos_heart_weight_for', false, 's', 'smallint', array['search_path=""']),
            ('kudos_hearts_before_insert', true, 'v', 'trigger', array['search_path=""']) $$,
  'trigger function is SECURITY DEFINER; weight_for is invoker, STABLE, smallint; both pin search_path to empty');
select is_empty(
  $$ select p.proname, a.grantee from pg_proc p cross join lateral aclexplode(coalesce(p.proacl, acldefault('f', p.proowner))) a
      where p.oid in ('public.kudos_hearts_before_insert()'::regprocedure, 'public.kudos_heart_weight_for(timestamptz)'::regprocedure)
        and a.privilege_type = 'EXECUTE' and (a.grantee = 0 or a.grantee in ('anon'::regrole, 'authenticated'::regrole)) $$,
  'PUBLIC, anon and authenticated cannot EXECUTE either function (no RPC)');

-- ── Fixtures (owner): accounts A and B, five unhearted kudos, a kudos sent by xuan, an ordinary "today" ──
insert into auth.users (id, instance_id, aud, role, email) values
  ('00000000-0000-0000-0000-0000000000a1', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', 'kudos.heart.a@example.invalid'),
  ('00000000-0000-0000-0000-0000000000b2', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', 'kudos.heart.b@example.invalid');
select set_config('kudos_test.k' || i, md5('kudos-seed:kudos:' || (99 + i))::uuid::text, true) from generate_series(1, 5) i;
select set_config('kudos_test.own', (select id::text from public.kudos where sender_id = md5('kudos-seed:sunner:xuan')::uuid
  and id <> all (array(select md5('kudos-seed:kudos:' || i)::uuid from generate_series(100, 104) i))
  order by created_at desc, id limit 1), true);
select set_config('kudos_test.claims_a',
  '{"sub":"00000000-0000-0000-0000-0000000000a1","role":"authenticated","email":"kudos.heart.a@example.invalid"}', true);
select set_config('kudos_test.today', (now() at time zone 'Asia/Ho_Chi_Minh')::date::text, true);
delete from public.special_days where day = current_setting('kudos_test.today')::date;

-- ── Ordinary day, as A (SC-002, SC-003, SC-005, SC-006, SC-012) ──
set local role authenticated;
select set_config('request.jwt.claims', current_setting('kudos_test.claims_a'), true);
select lives_ok($$ insert into public.kudos_hearts (kudos_id) values (current_setting('kudos_test.k1')::uuid) $$,
  'A hearts a kudos sending only kudos_id');
select results_eq($$ select user_id, weight from public.kudos_hearts where kudos_id = current_setting('kudos_test.k1')::uuid $$,
  $$ values ('00000000-0000-0000-0000-0000000000a1'::uuid, 1::smallint) $$, 'the row is A''s (auth.uid()) and weighs 1');
select lives_ok($$ insert into public.kudos_hearts (kudos_id, weight, created_at)
  values (current_setting('kudos_test.k2')::uuid, 2, '2000-01-01') $$, 'A sends weight 2 and an old created_at');
select results_eq($$ select weight, created_at = now() from public.kudos_hearts where kudos_id = current_setting('kudos_test.k2')::uuid $$,
  $$ values (1::smallint, true) $$, 'client weight and created_at are overwritten: 1 on an ordinary day, created now');
select throws_ok($$ insert into public.kudos_hearts (kudos_id) values (current_setting('kudos_test.k1')::uuid) $$,
  '23505', null, 'a second heart by A on the same kudos is a duplicate (23505)');
select throws_ok($$ insert into public.kudos_hearts (kudos_id, user_id)
  values (current_setting('kudos_test.k3')::uuid, '00000000-0000-0000-0000-0000000000b2') $$,
  '42501', 'new row violates row-level security policy for table "kudos_hearts"', 'a spoofed user_id is refused by RLS');
select throws_ok($$ insert into public.kudos_hearts (kudos_id) values (gen_random_uuid()) $$,
  '23503', null, 'a heart on a kudos that does not exist is refused (23503)');
select throws_ok($$ update public.kudos_hearts set weight = 2 where kudos_id = current_setting('kudos_test.k1')::uuid $$,
  '42501', 'permission denied for table kudos_hearts', 'no UPDATE: a stored weight cannot be changed');
select throws_ok($$ select day from public.special_days $$, '42501', 'permission denied for table special_days',
  'authenticated cannot read special_days');
select throws_ok($$ insert into public.special_days (day) values (current_date) $$, '42501', null,
  'authenticated cannot add a special day');
select throws_ok($$ select public.kudos_heart_weight_for(now()) $$, '42501', null, 'authenticated cannot call weight_for');
select results_eq($$ select user_id, count(*)::int from public.kudos_hearts group by user_id $$,
  $$ values ('00000000-0000-0000-0000-0000000000a1'::uuid, 2) $$,
  'A reads exactly its own 2 rows: none of the 29 seeded hearts, nobody else''s');

-- ── Self-heart (SC-004): sender's top-level JWT email, any case, user_metadata ignored ──
select set_config('request.jwt.claims', json_build_object('sub', md5('kudos-seed:user:xuan')::uuid, 'role', 'authenticated',
  'email', 'huynh.duong.xuan@example.invalid')::text, true);
select throws_ok($$ insert into public.kudos_hearts (kudos_id) values (current_setting('kudos_test.own')::uuid) $$,
  'P0001', 'cannot heart own kudos', 'the sender cannot heart their own kudos');
select set_config('request.jwt.claims', json_build_object('sub', md5('kudos-seed:user:xuan')::uuid, 'role', 'authenticated',
  'email', 'Huynh.Duong.XUAN@example.invalid', 'user_metadata', json_build_object('email', 'x@example.invalid'))::text, true);
select throws_ok($$ insert into public.kudos_hearts (kudos_id) values (current_setting('kudos_test.own')::uuid) $$,
  'P0001', 'cannot heart own kudos', 'the match ignores case, and a different user_metadata email does not evade it');
select set_config('request.jwt.claims', json_build_object('sub', '00000000-0000-0000-0000-0000000000a1', 'role', 'authenticated',
  'email', 'kudos.heart.a@example.invalid', 'user_metadata', json_build_object('email', 'huynh.duong.xuan@example.invalid'))::text, true);
select lives_ok($$ insert into public.kudos_hearts (kudos_id) values (current_setting('kudos_test.own')::uuid) $$,
  'a sender''s email in user_metadata does not make A the sender: the heart is recorded');
select set_config('request.jwt.claims', json_build_object('sub', md5('kudos-seed:user:xuan')::uuid, 'role', 'authenticated')::text, true);
select lives_ok($$ insert into public.kudos_hearts (kudos_id) values (current_setting('kudos_test.own')::uuid) $$,
  'no email claim: the sender is not recognised (spec A5 edge case), the heart is recorded under auth.uid()');

-- ── Delete (SC-007): own rows only, filtered (PostgREST shape) or not; B hearts k1 first ──
select set_config('request.jwt.claims',
  '{"sub":"00000000-0000-0000-0000-0000000000b2","role":"authenticated","email":"kudos.heart.b@example.invalid"}', true);
select lives_ok($$ insert into public.kudos_hearts (kudos_id) values (current_setting('kudos_test.k1')::uuid) $$, 'B hearts k1');
select set_config('request.jwt.claims', current_setting('kudos_test.claims_a'), true);
select is_empty($$ delete from public.kudos_hearts where kudos_id = current_setting('kudos_test.k1')::uuid
  and user_id = '00000000-0000-0000-0000-0000000000b2' returning user_id $$, 'A deleting B''s heart affects 0 rows');
select results_eq($$ delete from public.kudos_hearts where kudos_id = current_setting('kudos_test.k1')::uuid returning user_id $$,
  $$ values ('00000000-0000-0000-0000-0000000000a1'::uuid) $$, 'A un-hearts k1 (kudos_id filter only): exactly A''s row goes');
select lives_ok($$ delete from public.kudos_hearts $$, 'A deletes with no filter (only the DELETE policy applies)');
reset role;
select results_eq($$ select user_id = '00000000-0000-0000-0000-0000000000a1', count(*)::int from public.kudos_hearts group by 1 $$,
  $$ values (false, 31) $$, 'only A''s rows went: the 29 seeded hearts, B''s and the sender''s remain');

-- ── Special day today (SC-002, SC-003, BR-004): weight 2, client cannot lower it, re-heart follows the day ──
insert into public.special_days (day) values (current_setting('kudos_test.today')::date);
set local role authenticated;
select set_config('request.jwt.claims', current_setting('kudos_test.claims_a'), true);
select lives_ok($$ insert into public.kudos_hearts (kudos_id) values (current_setting('kudos_test.k3')::uuid) $$, 'A hearts k3');
select lives_ok($$ insert into public.kudos_hearts (kudos_id, weight) values (current_setting('kudos_test.k4')::uuid, 1) $$,
  'A hearts k4 sending weight 1');
select lives_ok($$ insert into public.kudos_hearts (kudos_id) values (current_setting('kudos_test.k1')::uuid) $$,
  'A re-hearts k1, un-hearted on an ordinary day');
select results_eq(
  $$ select weight from public.kudos_hearts where kudos_id in (current_setting('kudos_test.k3')::uuid,
       current_setting('kudos_test.k4')::uuid, current_setting('kudos_test.k1')::uuid) $$,
  $$ values (2::smallint), (2::smallint), (2::smallint) $$,
  'on a special day (Asia/Ho_Chi_Minh) every new heart weighs 2: plain, client-sent 1, and the re-heart');
select lives_ok($$ delete from public.kudos_hearts where kudos_id = current_setting('kudos_test.k3')::uuid $$, 'A un-hearts k3');
reset role;
delete from public.special_days where day = current_setting('kudos_test.today')::date;
set local role authenticated;
select lives_ok($$ insert into public.kudos_hearts (kudos_id) values (current_setting('kudos_test.k3')::uuid) $$,
  'A re-hearts k3 after today stopped being special');
select is((select weight from public.kudos_hearts where kudos_id = current_setting('kudos_test.k3')::uuid), 1::smallint,
  'special -> ordinary: the re-heart weighs 1 (the old weight 2 went with the deleted row)');

-- ── anon: nothing (SC-001) ──
reset role;
set local role anon;
select set_config('request.jwt.claims', '{"role":"anon"}', true);
select throws_ok($$ insert into public.kudos_hearts (kudos_id) values (current_setting('kudos_test.k2')::uuid) $$,
  '42501', 'permission denied for table kudos_hearts', 'anon cannot heart');
select throws_ok($$ select kudos_id from public.kudos_hearts $$, '42501', null, 'anon cannot read kudos_hearts');
select throws_ok($$ delete from public.kudos_hearts $$, '42501', null, 'anon cannot delete hearts');
select throws_ok($$ select day from public.special_days $$, '42501', null, 'anon cannot read special_days');
select throws_ok($$ select public.kudos_heart_weight_for(now()) $$, '42501', null, 'anon cannot call weight_for');

select * from finish();
rollback;
