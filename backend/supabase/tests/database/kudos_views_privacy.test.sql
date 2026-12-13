-- F005_KudosBoard · A0 (FR-601, FR-603, BR-011), SC-006, SC-008 + F006_KudosHeart BR-006, SC-009: the five owner-rights
-- read views are the app's only door to Kudos data, so their column lists are a security boundary. Pins the contract
-- (views, exact columns, no email / user_id, owner rights, grants, anon refused, no writes) and proves the views still
-- see the CALLER (auth.uid() and the JWT email are request settings, not the executing role) with two JWTs (V7).
-- Content, order, filters and stats: kudos_views_feed_and_stats.test.sql; anonymous senders masked in kudos_feed
-- (FR-291, SC-015): kudos_feed_anonymity.test.sql. Run `supabase db reset && supabase test db`.
begin;
create extension if not exists pgtap with schema extensions;

select plan(45);

-- ── Contract (integration-contract.md § 3): five views, exact columns and types. Adding a column = security review ──
select has_view('public', v, format('public.%s exists', v))
  from unnest(array['kudos_feed', 'kudos_spotlight_receivers', 'kudos_my_stats', 'kudos_recent_gifts',
                    'kudos_filter_departments']) v;
select results_eq(
  $$ select c.relname::text collate "default", a.attname::text collate "default",
            format_type(a.atttypid, a.atttypmod) collate "default"
       from pg_attribute a join pg_class c on c.oid = a.attrelid
      where c.relnamespace = 'public'::regnamespace and a.attnum > 0 and not a.attisdropped
        and c.relname in ('kudos_feed', 'kudos_spotlight_receivers', 'kudos_my_stats', 'kudos_recent_gifts',
                          'kudos_filter_departments')
      order by c.relname collate "C", a.attnum $$,
  $$ values ('kudos_feed', 'id', 'uuid'), ('kudos_feed', 'sender_id', 'uuid'), ('kudos_feed', 'receiver_id', 'uuid'),
            ('kudos_feed', 'title', 'text'), ('kudos_feed', 'content', 'text'),
            ('kudos_feed', 'created_at', 'timestamp with time zone'), ('kudos_feed', 'sender_name', 'text'),
            ('kudos_feed', 'receiver_name', 'text'), ('kudos_feed', 'sender_department', 'text'),
            ('kudos_feed', 'receiver_department', 'text'), ('kudos_feed', 'sender_title_badge', 'text'),
            ('kudos_feed', 'receiver_title_badge', 'text'), ('kudos_feed', 'sender_kudos_received', 'integer'),
            ('kudos_feed', 'receiver_kudos_received', 'integer'), ('kudos_feed', 'hashtag_ids', 'uuid[]'),
            ('kudos_feed', 'hashtags', 'jsonb'), ('kudos_feed', 'hearts_count', 'integer'),
            ('kudos_feed', 'hearted_by_me', 'boolean'), ('kudos_feed', 'sent_by_me', 'boolean'),
            ('kudos_feed', 'is_anonymous', 'boolean'), ('kudos_feed', 'anonymous_name', 'text'),
            ('kudos_filter_departments', 'department_code', 'text'),
            ('kudos_my_stats', 'kudos_received', 'integer'), ('kudos_my_stats', 'kudos_sent', 'integer'),
            ('kudos_my_stats', 'hearts_received', 'integer'), ('kudos_my_stats', 'boxes_opened', 'integer'),
            ('kudos_my_stats', 'boxes_unopened', 'integer'), ('kudos_my_stats', 'is_special_day', 'boolean'),
            ('kudos_recent_gifts', 'opened_at', 'timestamp with time zone'), ('kudos_recent_gifts', 'gift_name_vn', 'text'),
            ('kudos_recent_gifts', 'gift_name_en', 'text'), ('kudos_recent_gifts', 'gift_name_ja', 'text'),
            ('kudos_recent_gifts', 'sunner_name', 'text'),
            ('kudos_spotlight_receivers', 'receiver_id', 'uuid'), ('kudos_spotlight_receivers', 'receiver_name', 'text'),
            ('kudos_spotlight_receivers', 'kudos_count', 'integer'),
            ('kudos_spotlight_receivers', 'last_kudos_at', 'timestamp with time zone') $$,
  'view columns: names, order and types exactly as the contract (kudos_feed = Android FEED_COLUMNS + hashtag_ids, with is_anonymous / anonymous_name appended by the Kudo detail plan)');
select hasnt_column('public', v, c, format('%s has no %s column', v, c))
  from unnest(array['kudos_feed', 'kudos_spotlight_receivers', 'kudos_my_stats', 'kudos_recent_gifts',
                    'kudos_filter_departments']) v
  cross join unnest(array['email', 'user_id']) c;
select results_eq(
  $$ select relname::text collate "default", relkind::text collate "default", relowner::regrole::text collate "default",
            reloptions collate "default"
       from pg_class where relnamespace = 'public'::regnamespace
        and relname in ('kudos_feed', 'kudos_spotlight_receivers', 'kudos_my_stats', 'kudos_recent_gifts',
                        'kudos_filter_departments')
      order by relname collate "C" $$,
  $$ values ('kudos_feed', 'v', 'postgres', array['security_invoker=false']),
            ('kudos_filter_departments', 'v', 'postgres', array['security_invoker=false']),
            ('kudos_my_stats', 'v', 'postgres', array['security_invoker=false']),
            ('kudos_recent_gifts', 'v', 'postgres', array['security_invoker=false']),
            ('kudos_spotlight_receivers', 'v', 'postgres', array['security_invoker=false']) $$,
  'plain views owned by postgres, security_invoker=false written explicitly (owner rights; base tables stay closed)');
-- An owner-rights write would skip RLS: on top of the SELECT-only grant below, no view accepts a write at all.
select is_empty(
  $$ select table_name from information_schema.views where table_schema = 'public'
        and table_name in ('kudos_feed', 'kudos_spotlight_receivers', 'kudos_my_stats', 'kudos_recent_gifts',
                           'kudos_filter_departments')
        and 'YES' in (is_updatable, is_insertable_into, is_trigger_updatable, is_trigger_deletable,
                      is_trigger_insertable_into) $$,
  'no Kudos view is updatable, insertable or deletable (no auto-update, no INSTEAD OF trigger)');

-- ── Grants: SELECT for authenticated only, nothing for anon (SC-006) ──
select table_privs_are('public', v, 'anon', array[]::text[], format('anon holds no privilege on %s', v))
  from unnest(array['kudos_feed', 'kudos_spotlight_receivers', 'kudos_my_stats', 'kudos_recent_gifts',
                    'kudos_filter_departments']) v;
select table_privs_are('public', v, 'authenticated', array['SELECT'], format('authenticated holds only SELECT on %s', v))
  from unnest(array['kudos_feed', 'kudos_spotlight_receivers', 'kudos_my_stats', 'kudos_recent_gifts',
                    'kudos_filter_departments']) v;

-- ── Fixtures (owner): accounts A and B match no sunner; A hearts n30 (4 seeded hearts); today is ordinary ──
insert into auth.users (id, instance_id, aud, role, email) values
  ('00000000-0000-0000-0000-0000000000c1', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', 'kudos.view.a@example.invalid'),
  ('00000000-0000-0000-0000-0000000000c2', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', 'kudos.view.b@example.invalid');
delete from public.special_days where day = (now() at time zone 'Asia/Ho_Chi_Minh')::date;
select set_config('kudos_test.k', md5('kudos-seed:kudos:30')::uuid::text, true);
insert into public.kudos_hearts (kudos_id, user_id)
  values (current_setting('kudos_test.k')::uuid, '00000000-0000-0000-0000-0000000000c1');
select set_config('kudos_test.sender_uid', u.id::text, true), set_config('kudos_test.sender_email', u.email, true),
       set_config('kudos_test.sender_sent', (select count(*) from public.kudos x where x.sender_id = s.id)::text, true)
  from public.kudos k join public.sunners s on s.id = k.sender_id join auth.users u on u.email = s.email
 where k.id = current_setting('kudos_test.k')::uuid;

-- ── anon: refused on every view (42501, not 0 rows) ──
set local role anon;
select set_config('request.jwt.claims', '{"role":"anon"}', true);
select throws_ok(format('select * from public.%I', v), '42501', format('permission denied for view %s', v),
                 format('anon cannot read %s', v))
  from unnest(array['kudos_feed', 'kudos_spotlight_receivers', 'kudos_my_stats', 'kudos_recent_gifts',
                    'kudos_filter_departments']) v;

-- ── A (V7 first JWT): counts see every heart, flags and stats are A's own ──
reset role;
set local role authenticated;
select set_config('request.jwt.claims',
  '{"sub":"00000000-0000-0000-0000-0000000000c1","role":"authenticated","email":"kudos.view.a@example.invalid"}', true);
select results_eq($$ select hearts_count, hearted_by_me, sent_by_me from public.kudos_feed where id = current_setting('kudos_test.k')::uuid $$,
  $$ values (5, true, false) $$, 'A: hearts_count counts every heart on n30 (4 seeded + A''s), hearted_by_me true');
select results_eq($$ select kudos_id, user_id from public.kudos_hearts $$,
  $$ values (current_setting('kudos_test.k')::uuid, '00000000-0000-0000-0000-0000000000c1'::uuid) $$,
  'A''s direct select on kudos_hearts returns only A''s row: the other hearts and their givers stay hidden');
select is_empty($$ select id from public.kudos_feed where hearted_by_me and id <> current_setting('kudos_test.k')::uuid $$,
  'A: hearted_by_me is false on every other kudos');
select is_empty($$ select id from public.kudos_feed where sent_by_me $$, 'A matches no sunner: sent_by_me false everywhere');
select results_eq($$ select * from public.kudos_my_stats $$, $$ values (0, 0, 0, 0, 0, false) $$,
  'A matches no sunner: kudos_my_stats returns exactly one row of zeros (0 rows would fail the client)');

-- ── B (V7 second JWT, same session): same count, B's own flag ──
select set_config('request.jwt.claims',
  '{"sub":"00000000-0000-0000-0000-0000000000c2","role":"authenticated","email":"kudos.view.b@example.invalid"}', true);
select results_eq($$ select hearts_count, hearted_by_me, sent_by_me from public.kudos_feed where id = current_setting('kudos_test.k')::uuid $$,
  $$ values (5, false, false) $$, 'B: same hearts_count, hearted_by_me false: the view follows the JWT, not the role');
select is_empty($$ select kudos_id from public.kudos_hearts $$, 'B reads no heart row directly (B has none)');

-- ── sent_by_me: top-level JWT email, any case; user_metadata ignored; no email claim = nobody ──
select set_config('request.jwt.claims', json_build_object('sub', current_setting('kudos_test.sender_uid'),
  'role', 'authenticated', 'email', upper(current_setting('kudos_test.sender_email')))::text, true);
select results_eq($$ select hearts_count, hearted_by_me, sent_by_me from public.kudos_feed where id = current_setting('kudos_test.k')::uuid $$,
  $$ values (5, false, true) $$, 'n30''s sender (JWT email upper-cased): sent_by_me true, own heart flag false');
select is((select count(*)::int from public.kudos_feed where sent_by_me), current_setting('kudos_test.sender_sent')::int,
  'sent_by_me marks exactly the kudos the caller''s sunner sent');
select set_config('request.jwt.claims', json_build_object('sub', '00000000-0000-0000-0000-0000000000c1', 'role', 'authenticated',
  'email', 'kudos.view.a@example.invalid', 'user_metadata', json_build_object('email', current_setting('kudos_test.sender_email')))::text, true);
select is_empty($$ select id from public.kudos_feed where sent_by_me $$,
  'a sender''s email in user_metadata does not make A the sender');
select set_config('request.jwt.claims',
  json_build_object('sub', current_setting('kudos_test.sender_uid'), 'role', 'authenticated')::text, true);
select is_empty($$ select id from public.kudos_feed where sent_by_me $$, 'no email claim: nobody is the sender');
select results_eq($$ select * from public.kudos_my_stats $$, $$ values (0, 0, 0, 0, 0, false) $$,
  'no email claim: kudos_my_stats still returns one row of zeros');

select * from finish();
rollback;
