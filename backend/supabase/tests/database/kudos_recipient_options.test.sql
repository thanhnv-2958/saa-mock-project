-- F007_KudosCompose · A2 (FR-014, FR-605), SC-005, SC-001: the recipient view kudos_recipient_options, the Write Kudo
-- screen's only door to the sunner list. Owner rights (sunners stays closed), exactly id / full_name / department_code
-- (never email), the caller left out by the top-level JWT email in any case, SELECT for authenticated only. Adding a
-- column is a security decision: change integration-contract.md § 3 and the column list below together.
-- Needs the seed rows: run `supabase db reset && supabase test db` from backend/.
begin;
create extension if not exists pgtap with schema extensions;

select plan(16);

-- Rows of a query as one jsonb array, or {"error": ...} when it fails.
create function pg_temp.rows_json(query text) returns jsonb language plpgsql as $f$
declare result jsonb;
begin
  execute format('select coalesce(jsonb_agg(to_jsonb(q)), ''[]''::jsonb) from (%s) q', query) into result;
  return result;
exception when others then
  return jsonb_build_object('error', sqlstate || ' ' || sqlerrm);
end $f$;
-- request.jwt.claims for an account with this top-level email (NULL = no email claim).
create function pg_temp.claims(p_email text) returns text language sql as $f$
  select set_config('request.jwt.claims', jsonb_strip_nulls(jsonb_build_object('sub', md5(coalesce(p_email, '-'))::uuid,
    'role', 'authenticated', 'email', p_email))::text, true) $f$;
-- What a caller with this sunner key should read, worked out as owner from sunners (id order).
create function pg_temp.expected(p_key text) returns jsonb language sql as $f$
  select coalesce(jsonb_agg(jsonb_build_object('id', s.id, 'full_name', s.full_name, 'department_code', s.department_code)
                            order by s.id), '[]'::jsonb)
    from public.sunners s where s.id <> md5('kudos-seed:sunner:' || p_key)::uuid $f$;
select set_config('kudos_test.linh', pg_temp.expected('linh')::text, true),
       set_config('kudos_test.xuan', pg_temp.expected('xuan')::text, true);

-- ── Contract (integration-contract.md § 3): the view, its exact columns, owner rights, grants ──
select has_view('public', 'kudos_recipient_options', 'public.kudos_recipient_options exists');
select results_eq(
  $$ select a.attname::text collate "default", format_type(a.atttypid, a.atttypmod) collate "default"
       from pg_attribute a join pg_class c on c.oid = a.attrelid
      where c.relnamespace = 'public'::regnamespace and c.relname = 'kudos_recipient_options'
        and a.attnum > 0 and not a.attisdropped
      order by a.attnum $$,
  $$ values ('id', 'uuid'), ('full_name', 'text'), ('department_code', 'text') $$,
  'columns exactly id uuid, full_name text, department_code text (no email, no user_id)');
select results_eq(
  $$ select relkind::text collate "default", relowner::regrole::text collate "default", reloptions collate "default"
       from pg_class where relnamespace = 'public'::regnamespace and relname = 'kudos_recipient_options' $$,
  $$ values ('v', 'postgres', array['security_invoker=false']) $$,
  'a plain view owned by postgres, security_invoker=false written explicitly (owner rights; sunners stays closed)');
select table_privs_are('public', 'kudos_recipient_options', 'anon', array[]::text[], 'anon holds no privilege on the view');
select table_privs_are('public', 'kudos_recipient_options', 'authenticated', array['SELECT'],
  'authenticated holds only SELECT on the view (no write through an owner-rights view)');

-- ── anon: refused (SC-001) ──
set local role anon;
select set_config('request.jwt.claims', '{"role":"anon"}', true);
select is(pg_temp.rows_json($$ select id from public.kudos_recipient_options $$),
  '{"error": "42501 permission denied for view kudos_recipient_options"}'::jsonb, 'anon cannot read the view');

-- ── Caller left out, by the JWT email in any case (SC-005) ──
reset role;
set local role authenticated;
select pg_temp.claims('NGUYEN.Hoang.Linh@Example.Invalid');
select is(pg_temp.rows_json($$ select id, full_name, department_code from public.kudos_recipient_options order by id $$),
  current_setting('kudos_test.linh')::jsonb, 'linh (email in another case) reads every other sunner, not herself');
select is(pg_temp.rows_json($$ select count(*)::int as n from public.kudos_recipient_options
                                where id = md5('kudos-seed:sunner:linh')::uuid $$),
  '[{"n": 0}]'::jsonb, '... her own row is not in the list');
select pg_temp.claims('huynh.duong.xuan@example.invalid');
select is(pg_temp.rows_json($$ select id, full_name, department_code from public.kudos_recipient_options order by id $$),
  current_setting('kudos_test.xuan')::jsonb, 'xuan reads a different list: linh in it, xuan not (the view follows the JWT)');
select pg_temp.claims('nobody@example.invalid');
select is(pg_temp.rows_json($$ select id, full_name, department_code from public.kudos_recipient_options order by id $$),
  '[]'::jsonb, 'an account matching no sunner (a Google account that is not a sunner) reads no row: the roster is for sunners');
select pg_temp.claims(null);
select is(pg_temp.rows_json($$ select id from public.kudos_recipient_options $$), '[]'::jsonb,
  'no email claim: no row (the caller is no sunner)');

-- ── No write through the view; the base tables stay closed to authenticated (SC-001) ──
select pg_temp.claims('nguyen.hoang.linh@example.invalid');
select throws_ok(v.sql, '42501', null, v.label)
  from (values ($$ update public.kudos_recipient_options set full_name = 'x' $$, 'authenticated cannot UPDATE through the view'),
               ($$ delete from public.kudos_recipient_options $$, 'authenticated cannot DELETE through the view'),
               ($$ select email from public.sunners $$, 'authenticated still cannot read sunners'),
               ($$ select id from public.kudos $$, 'authenticated still cannot read kudos'),
               ($$ select kudos_id from public.kudos_hashtags $$, 'authenticated still cannot read kudos_hashtags')) v (sql, label);

select * from finish();
rollback;
