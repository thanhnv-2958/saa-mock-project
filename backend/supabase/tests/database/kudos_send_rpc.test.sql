-- F007_KudosCompose · A0, A8 (FR-013, FR-605, FR-606, FR-609, BR-020..BR-023, BR-030), SC-002, SC-003, SC-004, SC-013,
-- US017, US018: public.send_kudos, the only write path for a new Kudos (kudos + kudos_hashtags in one call). The sender
-- comes from the top-level JWT email (any case, never user_metadata); every refusal leaves no kudos / kudos_hashtags
-- row; a resend of the same p_id by the same sender returns it and writes nothing, by another sender fails. Also the
-- two length CHECKs on kudos (the table layer under the function) and kudos_feed masking an anonymous Kudos sent here.
-- Content is a Markdown string (BR-031): the function and kudos_content_max_length bound its raw char_length at 4000
-- (migration *_raise_kudos_content_raw_max_length.sql, recreating send_kudos); the contract block below is the
-- regression guard that the recreated function kept its definer, search_path, grants and single signature.
-- Every call goes through rows_json / throws_ok / lives_ok, so a missing function fails assertions, not the file.
-- Needs the seed rows: run `supabase db reset && supabase test db` from backend/.
begin;
create extension if not exists pgtap with schema extensions;

select plan(50);

-- Rows of a query as one jsonb array, or {"error": ...} when it fails.
create function pg_temp.rows_json(query text) returns jsonb language plpgsql as $f$
declare result jsonb;
begin
  execute format('select coalesce(jsonb_agg(to_jsonb(q)), ''[]''::jsonb) from (%s) q', query) into result;
  return result;
exception when others then
  return jsonb_build_object('error', sqlstate || ' ' || sqlerrm);
end $f$;
-- Fixture ids: seed sunners and hashtags by key, test Kudos ids by number (1..99 accepted, 100+ refused).
create function pg_temp.sunner(k text) returns uuid language sql as $f$ select md5('kudos-seed:sunner:' || k)::uuid $f$;
create function pg_temp.kid(n int) returns uuid language sql as $f$ select md5('kudos-send-test:' || n)::uuid $f$;
create function pg_temp.tags(variadic i int[]) returns uuid[] language sql as $f$
  select array(select md5('kudos-seed:hashtag:' || (array['Dedicated', 'Inspring', 'High-perorming', 'BE PROFESSIONAL',
                 'BE OPTIMISTIC', 'BE A TEAM'])[x])::uuid from unnest(i) with ordinality u(x, o) order by o) $f$;
-- SQL text of one send_kudos call (NULL arguments stay NULL).
create function pg_temp.send_sql(p_id uuid, p_receiver uuid, p_title text, p_content text, p_tags uuid[],
  p_anon boolean default false, p_name text default null) returns text language sql as $f$
  select format('select public.send_kudos(%L::uuid, %L::uuid, %L::text, %L::text, %L::uuid[], %L::boolean, %L::text) as id',
                p_id, p_receiver, p_title, p_content, p_tags, p_anon, p_name) $f$;
-- A 1001-character raw Markdown content (every marker of the subset and a mention): over the old 1000 bound, and the
-- server must store it as is (it never parses Markdown, RISK-06).
create function pg_temp.markdown_1001() returns text language sql as $f$
  select m || repeat('ằ', 1001 - char_length(m))
    from (select '1. **Cảm ơn** *em* ~~đã~~ [hỗ trợ](https://example.invalid/a?b=1) @[Dương thúy An]('
                 || md5('kudos-seed:sunner:an')::uuid || E')\n> ' as m) s $f$;
-- request.jwt.claims for an account with this top-level email (NULL = no email claim) and optional user_metadata email.
create function pg_temp.claims(p_email text, p_meta_email text default null, p_anonymous boolean default null) returns text
  language sql as $f$
  select set_config('request.jwt.claims', jsonb_strip_nulls(jsonb_build_object('sub', md5(coalesce(p_email, '-'))::uuid,
    'role', 'authenticated', 'email', p_email, 'is_anonymous', p_anonymous,
    'user_metadata', case when p_meta_email is not null then jsonb_build_object('email', p_meta_email) end))::text, true) $f$;

-- ── Contract (integration-contract.md § 3): signature, definer, search_path '', EXECUTE for authenticated only ──
select has_function('public', 'send_kudos', array['uuid', 'uuid', 'text', 'text', 'uuid[]', 'boolean', 'text'],
  'public.send_kudos(uuid, uuid, text, text, uuid[], boolean, text) exists');
select function_returns('public', 'send_kudos', array['uuid', 'uuid', 'text', 'text', 'uuid[]', 'boolean', 'text'], 'uuid',
  'send_kudos returns uuid (the Kudos id)');
select is_definer('public', 'send_kudos', array['uuid', 'uuid', 'text', 'text', 'uuid[]', 'boolean', 'text'],
  'send_kudos is SECURITY DEFINER (authenticated has no grant on kudos, sunners, kudos_hashtags)');
select is(pg_temp.rows_json($$ select provolatile, proconfig from pg_proc
                                where oid = 'public.send_kudos(uuid,uuid,text,text,uuid[],boolean,text)'::regprocedure $$),
  '[{"provolatile": "v", "proconfig": ["search_path=\"\""]}]'::jsonb, 'send_kudos is VOLATILE and pins search_path to empty');
select function_privs_are('public', 'send_kudos', array['uuid', 'uuid', 'text', 'text', 'uuid[]', 'boolean', 'text'],
  'anon', array[]::text[], 'anon cannot EXECUTE send_kudos');
select function_privs_are('public', 'send_kudos', array['uuid', 'uuid', 'text', 'text', 'uuid[]', 'boolean', 'text'],
  'authenticated', array['EXECUTE'], 'authenticated can EXECUTE send_kudos');
select is(pg_temp.rows_json($$ select a.grantee from pg_proc p cross join lateral aclexplode(coalesce(p.proacl, acldefault('f', p.proowner))) a
                                where p.oid = 'public.send_kudos(uuid,uuid,text,text,uuid[],boolean,text)'::regprocedure
                                  and a.privilege_type = 'EXECUTE' and a.grantee = 0 $$),
  '[]'::jsonb, 'PUBLIC holds no EXECUTE on send_kudos');
select is(pg_temp.rows_json($$ select count(*)::int as n from pg_proc
                                where proname = 'send_kudos' and pronamespace = 'public'::regnamespace $$),
  '[{"n": 1}]'::jsonb, 'exactly one send_kudos overload (recreating it left no second signature behind)');

-- ── Table layer (FR-013, SC-004): the two CHECKs refuse even the owner; NULL titles of old rows stay legal ──
select is(pg_temp.rows_json($$ select conname from pg_constraint where conrelid = 'public.kudos'::regclass and contype = 'c'
                                  and conname in ('kudos_title_max_length', 'kudos_content_max_length') order by conname $$),
  '[{"conname": "kudos_content_max_length"}, {"conname": "kudos_title_max_length"}]'::jsonb,
  'kudos has the CHECKs kudos_title_max_length and kudos_content_max_length');
select throws_ok(format($$ insert into public.kudos (sender_id, receiver_id, title, content) values (%L, %L, %L, %L) $$,
                        pg_temp.sunner('linh'), pg_temp.sunner('quy'), v.title, v.content), '23514',
                 format('new row for relation "kudos" violates check constraint "%s"', v.constraint_name), v.label)
  from (values (repeat('Ằ', 101), 'Cảm ơn', 'kudos_title_max_length',
                'a direct insert with a 101-character title is refused by kudos_title_max_length'),
               ('Cảm ơn', repeat('ằ', 4001), 'kudos_content_max_length',
                'a direct insert with a 4001-character raw content is refused by kudos_content_max_length'))
       v (title, content, constraint_name, label);
select lives_ok(format($$ insert into public.kudos (sender_id, receiver_id, title, content)
                          values (%L, %L, null, 'Cảm ơn'), (%L, %L, %L, %L) $$, pg_temp.sunner('linh'), pg_temp.sunner('quy'),
                       pg_temp.sunner('linh'), pg_temp.sunner('quy'), repeat('Ằ', 100), repeat('ằ', 4000)),
  'a NULL title, a 100-character title and a 4000-character raw content are accepted (counted in characters)');

-- ── anon: no EXECUTE (SC-001) ──
set local role anon;
select set_config('request.jwt.claims', '{"role":"anon"}', true);
select throws_ok(pg_temp.send_sql(pg_temp.kid(100), pg_temp.sunner('quy'), 'Cảm ơn', 'Cảm ơn', pg_temp.tags(1)),
  '42501', 'permission denied for function send_kudos', 'anon cannot call send_kudos');

-- ── Sender from the JWT only (SC-002, BR-020, BR-021) ──
reset role;
set local role authenticated;
select pg_temp.claims('nobody@example.invalid', 'nguyen.hoang.linh@example.invalid');
select throws_ok(pg_temp.send_sql(pg_temp.kid(101), pg_temp.sunner('quy'), 'Cảm ơn', 'Cảm ơn', pg_temp.tags(1)),
  'P0001', 'sender_not_found', 'an account matching no sunner is refused, a sunner''s email in user_metadata does not help');
select pg_temp.claims(null);
select throws_ok(pg_temp.send_sql(pg_temp.kid(102), pg_temp.sunner('quy'), 'Cảm ơn', 'Cảm ơn', pg_temp.tags(1)),
  'P0001', 'sender_not_found', 'no email claim: no sender, refused');
select pg_temp.claims('nguyen.hoang.linh@example.invalid', null, true);
select throws_ok(pg_temp.send_sql(pg_temp.kid(104), pg_temp.sunner('quy'), 'Cảm ơn', 'Cảm ơn', pg_temp.tags(1)),
  'P0001', 'sender_not_found', 'an anonymous-sign-in JWT is refused even with a sunner''s email');
select pg_temp.claims('Nguyen.Hoang.LINH@example.invalid');
select throws_ok(pg_temp.send_sql(pg_temp.kid(103), pg_temp.sunner('linh'), 'Cảm ơn', 'Cảm ơn', pg_temp.tags(1)),
  'P0001', 'invalid_kudos', 'a Kudos to oneself is refused');

-- ── Happy path (US017 #1): returns p_id; sender = JWT sunner (email in another case); trimmed; duplicate hashtag once ──
select is(pg_temp.rows_json(pg_temp.send_sql(pg_temp.kid(1), pg_temp.sunner('quy'), '  Cảm ơn  ', '  Cảm ơn em đã hỗ trợ  ',
                                             pg_temp.tags(1, 2, 1))),
  jsonb_build_array(jsonb_build_object('id', pg_temp.kid(1))), 'send_kudos returns the p_id it was given');
-- Boundaries (SC-004): 100 / 4000 raw / 50 characters after trimming are accepted; 7 ids with 5 distinct are accepted.
select lives_ok(pg_temp.send_sql(pg_temp.kid(2), pg_temp.sunner('quy'), '  ' || repeat('Ằ', 100) || '  ', repeat('ằ', 4000),
                                 pg_temp.tags(1), true, ' ' || repeat('Ẩ', 50) || ' '),
  'an anonymous Kudos with a 100-character title, 4000-character raw content and 50-character name is accepted');
select is(pg_temp.rows_json(pg_temp.send_sql(pg_temp.kid(5), pg_temp.sunner('quy'), 'Cảm ơn', pg_temp.markdown_1001(),
                                             pg_temp.tags(1))),
  jsonb_build_array(jsonb_build_object('id', pg_temp.kid(5))),
  'a 1001-character raw Markdown content (over the old 1000 bound) is accepted');
select lives_ok(pg_temp.send_sql(pg_temp.kid(3), pg_temp.sunner('quy'), 'Cảm ơn', 'Cảm ơn', pg_temp.tags(1, 2, 3, 4, 5, 5, 1)),
  'seven hashtag ids with five distinct are accepted (counted after de-duplication)');
select lives_ok(pg_temp.send_sql(pg_temp.kid(4), pg_temp.sunner('quy'), 'Cảm ơn', 'Cảm ơn', pg_temp.tags(2), false, 'Bí ẩn'),
  'a Kudos that is not anonymous but carries an anonymous name is accepted');

-- ── Refusals (SC-003, SC-004, FR-609): fixed P0001 message or the FK code, and nothing written ──
select throws_ok(pg_temp.send_sql(pg_temp.kid(v.n), coalesce(v.receiver, pg_temp.sunner('quy')), v.title, v.content, v.tags,
                                  v.anon, v.name), v.code, v.msg, v.label)
  from (values
    (110, null::uuid, 'Cảm ơn', 'Cảm ơn', '{}'::uuid[], false, null::text, 'P0001', 'invalid_kudos', 'no hashtag is refused'),
    (111, null, 'Cảm ơn', 'Cảm ơn', null, false, null, 'P0001', 'invalid_kudos', 'a NULL hashtag array is refused'),
    (112, null, 'Cảm ơn', 'Cảm ơn', pg_temp.tags(1) || null::uuid, false, null, 'P0001', 'invalid_kudos', 'a NULL hashtag id is refused'),
    (113, null, 'Cảm ơn', 'Cảm ơn', pg_temp.tags(1, 2, 3, 4, 5, 6), false, null, 'P0001', 'invalid_kudos', 'six distinct hashtags are refused'),
    (114, null, 'Cảm ơn', 'Cảm ơn', pg_temp.tags(1) || md5('no-such-hashtag')::uuid, false, null, '23503', null,
     'an unknown hashtag is refused by the FK and the Kudos row is rolled back with it'),
    (115, md5('no-such-sunner')::uuid, 'Cảm ơn', 'Cảm ơn', pg_temp.tags(1), false, null, '23503', null, 'an unknown receiver is refused (FK)'),
    (116, null, null, 'Cảm ơn', pg_temp.tags(1), false, null, 'P0001', 'invalid_kudos', 'a NULL title is refused'),
    (117, null, '   ', 'Cảm ơn', pg_temp.tags(1), false, null, 'P0001', 'invalid_kudos', 'a title of spaces is refused'),
    (118, null, E'\t\n', 'Cảm ơn', pg_temp.tags(1), false, null, 'P0001', 'invalid_kudos', 'a tab/newline title is refused'),
    (119, null, repeat('Ằ', 101), 'Cảm ơn', pg_temp.tags(1), false, null, 'P0001', 'invalid_kudos', 'a 101-character title is refused'),
    (120, null, 'Cảm ơn', null, pg_temp.tags(1), false, null, 'P0001', 'invalid_kudos', 'a NULL content is refused'),
    (121, null, 'Cảm ơn', E'  \n ', pg_temp.tags(1), false, null, 'P0001', 'invalid_kudos', 'a blank content is refused'),
    (122, null, 'Cảm ơn', repeat('ằ', 4001), pg_temp.tags(1), false, null, 'P0001', 'invalid_kudos', 'a 4001-character raw content is refused'),
    (123, null, 'Cảm ơn', 'Cảm ơn', pg_temp.tags(1), true, null, 'P0001', 'invalid_kudos', 'anonymous without a name is refused'),
    (124, null, 'Cảm ơn', 'Cảm ơn', pg_temp.tags(1), true, '   ', 'P0001', 'invalid_kudos', 'anonymous with a blank name is refused'),
    (125, null, 'Cảm ơn', 'Cảm ơn', pg_temp.tags(1), true, repeat('Ẩ', 51), 'P0001', 'invalid_kudos', 'a 51-character anonymous name is refused'),
    (126, null, 'Cảm ơn', 'Cảm ơn', pg_temp.tags(1), null, null, 'P0001', 'invalid_kudos', 'a NULL p_is_anonymous is refused')
  ) v (n, receiver, title, content, tags, anon, name, code, msg, label);
select throws_ok(format($$ select public.send_kudos(null, %L, 'Cảm ơn', 'Cảm ơn', %L, false, null) $$,
                        pg_temp.sunner('quy'), pg_temp.tags(1)), 'P0001', 'invalid_kudos', 'a NULL p_id is refused');

-- ── Idempotency (SC-013, BR-030, US017 #3) ──
select is(pg_temp.rows_json(pg_temp.send_sql(pg_temp.kid(1), pg_temp.sunner('an'), 'Khác', 'Nội dung khác', pg_temp.tags(3))),
  jsonb_build_array(jsonb_build_object('id', pg_temp.kid(1))), 'the same sender resending p_id gets the same id back');
select pg_temp.claims('huynh.duong.xuan@example.invalid');
select throws_ok(pg_temp.send_sql(pg_temp.kid(1), pg_temp.sunner('quy'), 'Cảm ơn', 'Cảm ơn', pg_temp.tags(1)),
  'P0001', 'kudos_id_unavailable', 'another sender using an existing p_id is refused (same message for every foreign id)');

-- ── kudos_feed masks an anonymous Kudos sent through the function (US018 #1), still sent_by_me for its sender ──
select pg_temp.claims('nguyen.hoang.linh@example.invalid');
select is(pg_temp.rows_json(format($$ select sender_id, sender_name, sender_department, sender_title_badge, sender_kudos_received,
                                             is_anonymous, anonymous_name, sent_by_me from public.kudos_feed where id = %L $$, pg_temp.kid(2))),
  jsonb_build_array(jsonb_build_object('sender_id', null, 'sender_name', null, 'sender_department', null, 'sender_title_badge', null,
    'sender_kudos_received', null, 'is_anonymous', true, 'anonymous_name', repeat('Ẩ', 50), 'sent_by_me', true)),
  'kudos_feed returns no sender column for the anonymous Kudos, and sent_by_me for its sender');

-- ── What was stored (as owner) ──
reset role;
select is(pg_temp.rows_json(format($$ select sender_id, receiver_id, title, content, is_anonymous, anonymous_name,
                                             array(select hashtag_id from public.kudos_hashtags h where h.kudos_id = k.id order by 1) as tags
                                        from public.kudos k where id = %L $$, pg_temp.kid(1))),
  jsonb_build_array(jsonb_build_object('sender_id', pg_temp.sunner('linh'), 'receiver_id', pg_temp.sunner('quy'),
    'title', 'Cảm ơn', 'content', 'Cảm ơn em đã hỗ trợ', 'is_anonymous', false, 'anonymous_name', null,
    'tags', (select to_jsonb(array(select unnest(pg_temp.tags(1, 2)) order by 1))))),
  'one row: sender from the JWT, trimmed text, two hashtags (duplicate once); the resend and the foreign call changed nothing');
select is(pg_temp.rows_json(format($$ select char_length(title) as t, char_length(content) as c, is_anonymous, anonymous_name
                                        from public.kudos where id = %L $$, pg_temp.kid(2))),
  jsonb_build_array(jsonb_build_object('t', 100, 'c', 4000, 'is_anonymous', true, 'anonymous_name', repeat('Ẩ', 50))),
  'boundary Kudos stored with a 100-character title, 4000-character content and the trimmed 50-character name');
select is(pg_temp.rows_json(format($$ select content from public.kudos where id = %L $$, pg_temp.kid(5))),
  jsonb_build_array(jsonb_build_object('content', pg_temp.markdown_1001())),
  'the 1001-character Markdown content is stored character for character (the server does not parse Markdown)');
select is(pg_temp.rows_json(format($$ select count(*)::int as n from public.kudos_hashtags where kudos_id = %L $$, pg_temp.kid(3))),
  '[{"n": 5}]'::jsonb, 'five kudos_hashtags rows for the seven ids with five distinct');
select is(pg_temp.rows_json(format($$ select is_anonymous, anonymous_name from public.kudos where id = %L $$, pg_temp.kid(4))),
  '[{"is_anonymous": false, "anonymous_name": null}]'::jsonb, 'not anonymous: anonymous_name stored as NULL (BR-024)');
select is_empty($$ select id from public.kudos where id = any (array(select pg_temp.kid(n) from generate_series(100, 199) n)) $$,
  'no refused call left a kudos row (atomic, incl. the unknown-hashtag case)');
select is_empty($$ select kudos_id from public.kudos_hashtags
                    where kudos_id = any (array(select pg_temp.kid(n) from generate_series(100, 199) n)) $$,
  'no refused call left a kudos_hashtags row');

select * from finish();
rollback;
