-- F005_KudosBoard · A0 (FR-291, FR-292, BR-015, BR-016), SC-015: kudos_feed never returns the real sender of an
-- anonymous Kudos. sender_id, sender_name, sender_department, sender_title_badge and sender_kudos_received are NULL for
-- every caller, the sender included; the view adds is_anonymous and anonymous_name (NULL when not anonymous). The rules
-- stay: sent_by_me is still computed server-side (heart disabled, F006 trigger still refuses a self-heart with P0001),
-- kudos_my_stats still counts the Kudos and its hearts for the sender. Exact column list: kudos_views_privacy.test.sql;
-- every row against the base tables: kudos_views_feed_and_stats.test.sql. Run `supabase db reset && supabase test db`.
begin;
create extension if not exists pgtap with schema extensions;

select plan(17);

-- Rows of a query as one jsonb array, or {"error": ...} when it fails: checks on the two new columns fail as
-- assertions (not as an abort of the whole file) on a database that does not have them yet.
create function pg_temp.rows_json(query text) returns jsonb language plpgsql as $f$
declare result jsonb;
begin
  execute format('select coalesce(jsonb_agg(to_jsonb(q)), ''[]''::jsonb) from (%s) q', query) into result;
  return result;
exception when others then
  return jsonb_build_object('error', sqlstate || ' ' || sqlerrm);
end $f$;

-- ── Contract: two columns appended to kudos_feed, after sent_by_me ──
select results_eq(
  $$ select a.attnum::int, a.attname::text collate "default", format_type(a.atttypid, a.atttypmod) collate "default"
       from pg_attribute a join pg_class c on c.oid = a.attrelid
      where c.relnamespace = 'public'::regnamespace and c.relname = 'kudos_feed'
        and a.attname in ('is_anonymous', 'anonymous_name') and not a.attisdropped
      order by a.attnum $$,
  $$ values (20, 'is_anonymous', 'boolean'), (21, 'anonymous_name', 'text') $$,
  'kudos_feed gains is_anonymous boolean (20) and anonymous_name text (21)');

-- ── Fixture (owner): K, an anonymous Kudos from linh to quy (newest of all); today is ordinary ──
delete from public.special_days where day = (now() at time zone 'Asia/Ho_Chi_Minh')::date;
select set_config('anon_test.k', md5('kudos-anonymity-test:kudos')::uuid::text, true);
select set_config('anon_test.linh', md5('kudos-seed:sunner:linh')::uuid::text, true);
select set_config('anon_test.quy', md5('kudos-seed:sunner:quy')::uuid::text, true);
select set_config('anon_test.linh_sent', (select count(*) from public.kudos where sender_id = current_setting('anon_test.linh')::uuid)::text, true);
select set_config('anon_test.linh_hearts', (select coalesce(sum(h.weight), 0) from public.kudos_hearts h
  join public.kudos k on k.id = h.kudos_id where k.sender_id = current_setting('anon_test.linh')::uuid)::text, true);
insert into public.kudos (id, sender_id, receiver_id, title, content, created_at)
values (current_setting('anon_test.k')::uuid, current_setting('anon_test.linh')::uuid, current_setting('anon_test.quy')::uuid,
        'ẨN DANH', 'Kudos ẩn danh của pgTAP', timestamptz '2100-01-01 00:00:00+07');
select set_config('anon_test.quy_received', (select count(*) from public.kudos where receiver_id = current_setting('anon_test.quy')::uuid)::text, true);
select lives_ok(
  $$ update public.kudos set is_anonymous = true, anonymous_name = 'Anh Hùng Xạ Điêu' where id = current_setting('anon_test.k')::uuid $$,
  'fixture: K becomes anonymous');
-- An anonymous_name on a non-anonymous kudos is allowed by the CHECK; the view must still not return it.
select lives_ok(
  $$ update public.kudos set anonymous_name = 'Không ẩn danh' where id = md5('kudos-seed:kudos:4')::uuid $$,
  'fixture: a non-anonymous kudos carries an anonymous_name');

-- ── The sender's own JWT (linh): masked like everyone else, still recognised as the sender ──
set local role authenticated;
select set_config('request.jwt.claims', json_build_object('sub', md5('kudos-seed:user:linh')::uuid, 'role', 'authenticated',
  'email', 'nguyen.hoang.linh@example.invalid')::text, true);
select results_eq(
  $$ select sender_id, sender_name, sender_department, sender_title_badge, sender_kudos_received
       from public.kudos_feed where id = current_setting('anon_test.k')::uuid $$,
  $$ values (null::uuid, null::text, null::text, null::text, null::int) $$,
  'sender JWT: all five sender_* columns of the anonymous Kudos are NULL');
select is(pg_temp.rows_json($$ select is_anonymous, anonymous_name, sent_by_me from public.kudos_feed
                               where id = current_setting('anon_test.k')::uuid $$),
  '[{"is_anonymous": true, "anonymous_name": "Anh Hùng Xạ Điêu", "sent_by_me": true}]'::jsonb,
  'sender JWT: is_anonymous, anonymous_name, and sent_by_me still true (heart shown disabled)');
select results_eq(
  $$ select receiver_id, receiver_name, receiver_department, receiver_title_badge, receiver_kudos_received
       from public.kudos_feed where id = current_setting('anon_test.k')::uuid $$,
  $$ values (current_setting('anon_test.quy')::uuid, 'Nguyễn Văn Quy'::text, 'OPD'::text, null::text,
             current_setting('anon_test.quy_received')::int) $$,
  'the receiver side of the anonymous Kudos is unchanged');
select throws_ok($$ insert into public.kudos_hearts (kudos_id) values (current_setting('anon_test.k')::uuid) $$,
  'P0001', 'cannot heart own kudos', 'the anonymous sender still cannot heart their own Kudos (F006 trigger)');
select results_eq($$ select kudos_sent from public.kudos_my_stats $$,
  $$ values (current_setting('anon_test.linh_sent')::int + 1) $$,
  'kudos_my_stats.kudos_sent still counts the anonymous Kudos for its sender (BR-016)');
select is_empty(
  $$ select id from public.kudos_feed where id = current_setting('anon_test.k')::uuid
        and (sender_name = 'Nguyễn Hoàng Linh' or sender_id = current_setting('anon_test.linh')::uuid) $$,
  'filtering kudos_feed by the real sender''s name or id does not find the anonymous Kudos');

-- ── Another account (xuan): same mask, not the sender, may heart it ──
select set_config('request.jwt.claims', json_build_object('sub', md5('kudos-seed:user:xuan')::uuid, 'role', 'authenticated',
  'email', 'huynh.duong.xuan@example.invalid')::text, true);
select results_eq(
  $$ select sender_id, sender_name, sender_department, sender_title_badge, sender_kudos_received
       from public.kudos_feed where id = current_setting('anon_test.k')::uuid $$,
  $$ values (null::uuid, null::text, null::text, null::text, null::int) $$,
  'another JWT: all five sender_* columns of the anonymous Kudos are NULL');
select is(pg_temp.rows_json($$ select is_anonymous, anonymous_name, sent_by_me from public.kudos_feed
                               where id = current_setting('anon_test.k')::uuid $$),
  '[{"is_anonymous": true, "anonymous_name": "Anh Hùng Xạ Điêu", "sent_by_me": false}]'::jsonb,
  'another JWT: is_anonymous and anonymous_name, sent_by_me false');
select is(pg_temp.rows_json($$ select bool_and(num_nonnulls(sender_id, sender_name, sender_department, sender_title_badge,
                                                            sender_kudos_received) = 0) as all_masked,
                                      count(*) >= 2 as seed_and_fixture
                                 from public.kudos_feed where is_anonymous $$),
  '[{"all_masked": true, "seed_and_fixture": true}]'::jsonb,
  'every anonymous row (the seed''s and K) has all sender_* columns NULL');
select is(pg_temp.rows_json($$ select count(*)::int as named from public.kudos_feed where not is_anonymous and anonymous_name is not null $$),
  '[{"named": 0}]'::jsonb, 'anonymous_name is NULL on every non-anonymous row, even when the table has one');
select lives_ok($$ insert into public.kudos_hearts (kudos_id) values (current_setting('anon_test.k')::uuid) $$,
  'another account can heart the anonymous Kudos');
select results_eq($$ select hearts_count, hearted_by_me from public.kudos_feed where id = current_setting('anon_test.k')::uuid $$,
  $$ values (1, true) $$, 'the heart is counted and flagged as the caller''s');

-- ── Back to the sender: the heart on the anonymous Kudos counts for them (BR-016) ──
select set_config('request.jwt.claims', json_build_object('sub', md5('kudos-seed:user:linh')::uuid, 'role', 'authenticated',
  'email', 'nguyen.hoang.linh@example.invalid')::text, true);
select results_eq($$ select hearts_received from public.kudos_my_stats $$,
  $$ values (current_setting('anon_test.linh_hearts')::int + 1) $$,
  'kudos_my_stats.hearts_received adds the heart on the anonymous Kudos (weight 1 on an ordinary day)');

-- ── The other four views carry no sender column at all (A0 review) ──
reset role;
select is_empty(
  $$ select c.relname, a.attname from pg_attribute a join pg_class c on c.oid = a.attrelid
      where c.relnamespace = 'public'::regnamespace and a.attnum > 0 and not a.attisdropped and a.attname like '%sender%'
        and c.relname in ('kudos_spotlight_receivers', 'kudos_my_stats', 'kudos_recent_gifts', 'kudos_filter_departments') $$,
  'kudos_spotlight_receivers, kudos_my_stats, kudos_recent_gifts, kudos_filter_departments have no sender column');

select * from finish();
rollback;
