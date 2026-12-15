-- F007_KudosCompose · A11 policy, A12 (FR-016, FR-605, FR-607, FR-608, BR-028), SC-001, SC-006, SC-007: uploads into
-- kudos-images only under the folder of a Kudos the caller sent, named <kudos_id>/<1..5>.jpg (storage policy
-- kudos_images_objects_insert_own_kudos through public.is_kudos_sender), no overwrite / update / delete; and
-- public.record_kudos_images writing kudos_images only for objects that exist under the caller's own Kudos folder,
-- positions taken from the names, all or nothing. Inserts its own kudos and storage.objects rows (rolled back), so it
-- never depends on the seed files reaching the bucket. Run `supabase db reset && supabase test db` from backend/.
begin;
create extension if not exists pgtap with schema extensions;

select plan(65);

-- Rows of a query as one jsonb array, or {"error": ...} when it fails.
create function pg_temp.rows_json(query text) returns jsonb language plpgsql as $f$
declare result jsonb;
begin
  execute format('select coalesce(jsonb_agg(to_jsonb(q)), ''[]''::jsonb) from (%s) q', query) into result;
  return result;
exception when others then
  return jsonb_build_object('error', sqlstate || ' ' || sqlerrm);
end $f$;
-- request.jwt.claims for an account with this top-level email (NULL = no email claim) and optional user_metadata email.
create function pg_temp.claims(p_email text, p_meta_email text default null) returns text language sql as $f$
  select set_config('request.jwt.claims', jsonb_strip_nulls(jsonb_build_object('sub', md5(coalesce(p_email, '-'))::uuid,
    'role', 'authenticated', 'email', p_email,
    'user_metadata', case when p_meta_email is not null then jsonb_build_object('email', p_meta_email) end))::text, true) $f$;
-- SQL text of an upload (one storage.objects row) and of a record_kudos_images call.
create function pg_temp.upload_sql(p_name text, p_bucket text default 'kudos-images') returns text language sql as $f$
  select format('insert into storage.objects (bucket_id, name) values (%L, %L)', p_bucket, p_name) $f$;
create function pg_temp.record_sql(p_kudos uuid, p_paths text[]) returns text language sql as $f$
  select format('select public.record_kudos_images(%L::uuid, %L::text[])', p_kudos, p_paths) $f$;
create function pg_temp.own() returns text language sql as $f$ select md5('kudos-upload-test:own')::uuid::text $f$;
create function pg_temp.foreign_k() returns text language sql as $f$ select md5('kudos-upload-test:foreign')::uuid::text $f$;

-- Fixtures (owner): one Kudos sent by linh (own), one by xuan (foreign), a second private bucket.
insert into public.kudos (id, sender_id, receiver_id, content, created_at)
values (pg_temp.own()::uuid, md5('kudos-seed:sunner:linh')::uuid, md5('kudos-seed:sunner:quy')::uuid, 'Cảm ơn', '2000-01-01'),
       (pg_temp.foreign_k()::uuid, md5('kudos-seed:sunner:xuan')::uuid, md5('kudos-seed:sunner:quy')::uuid, 'Cảm ơn', '2000-01-01');
insert into storage.buckets (id, name, public) values ('pgtap-upload-other', 'pgtap-upload-other', false);

-- ── Contract (integration-contract.md § 3): two definer functions, EXECUTE for authenticated only; one INSERT policy ──
select has_function('public', 'is_kudos_sender', array['text'], 'public.is_kudos_sender(text) exists');
select has_function('public', 'record_kudos_images', array['uuid', 'text[]'], 'public.record_kudos_images(uuid, text[]) exists');
select is_definer('public', 'is_kudos_sender', array['text'], 'is_kudos_sender is SECURITY DEFINER (the policy runs as the caller)');
select is_definer('public', 'record_kudos_images', array['uuid', 'text[]'], 'record_kudos_images is SECURITY DEFINER');
select is(pg_temp.rows_json($$ select proname, provolatile, prorettype::regtype::text as returns, proconfig from pg_proc
                                where oid in ('public.is_kudos_sender(text)'::regprocedure,
                                              'public.record_kudos_images(uuid,text[])'::regprocedure) order by proname $$),
  '[{"proname": "is_kudos_sender", "provolatile": "s", "returns": "boolean", "proconfig": ["search_path=\"\""]},
    {"proname": "record_kudos_images", "provolatile": "v", "returns": "void", "proconfig": ["search_path=\"\""]}]'::jsonb,
  'is_kudos_sender STABLE boolean, record_kudos_images VOLATILE void; both pin search_path to empty');
select function_privs_are('public', v.fn, v.args, v.role, v.privs, format('%s: EXECUTE for %s is %s', v.fn, v.role, v.privs))
  from (values ('is_kudos_sender', array['text']::name[], 'anon', array[]::name[]),
               ('is_kudos_sender', array['text']::name[], 'authenticated', array['EXECUTE']::name[]),
               ('record_kudos_images', array['uuid', 'text[]']::name[], 'anon', array[]::name[]),
               ('record_kudos_images', array['uuid', 'text[]']::name[], 'authenticated', array['EXECUTE']::name[])) v (fn, args, role, privs);
select is(pg_temp.rows_json($$ select p.proname from pg_proc p cross join lateral aclexplode(coalesce(p.proacl, acldefault('f', p.proowner))) a
                                where p.oid in ('public.is_kudos_sender(text)'::regprocedure, 'public.record_kudos_images(uuid,text[])'::regprocedure)
                                  and a.privilege_type = 'EXECUTE' and a.grantee = 0 $$),
  '[]'::jsonb, 'PUBLIC holds no EXECUTE on either function');
select policies_are('storage', 'objects', array['kudos_images_objects_select_authenticated', 'kudos_images_objects_insert_own_kudos'],
  'storage.objects: the read policy and one INSERT policy, no UPDATE or DELETE policy');
select policy_cmd_is('storage', 'objects', 'kudos_images_objects_insert_own_kudos', 'insert', 'the new policy covers INSERT only');
select policy_roles_are('storage', 'objects', 'kudos_images_objects_insert_own_kudos', array['authenticated'],
  'the new policy is for authenticated only');

-- ── Upload as linh (SC-006): own Kudos folder, <1..5>.jpg; email matched in any case ──
set local role authenticated;
select pg_temp.claims('nguyen.hoang.linh@example.invalid');
select lives_ok(pg_temp.upload_sql(pg_temp.own() || '/1.jpg'), 'linh uploads <own kudos>/1.jpg');
select pg_temp.claims('NGUYEN.HOANG.LINH@EXAMPLE.INVALID');
select lives_ok(pg_temp.upload_sql(pg_temp.own() || '/2.jpg'), 'linh (email in upper case) uploads <own kudos>/2.jpg');
select throws_ok(pg_temp.upload_sql(v.name, v.bucket), '42501', null, v.label)
  from (values (pg_temp.foreign_k() || '/1.jpg', 'kudos-images', 'into the folder of a Kudos sent by someone else'),
               (pg_temp.own() || '/6.jpg', 'kudos-images', 'position 6'),
               (pg_temp.own() || '/0.jpg', 'kudos-images', 'position 0'),
               (pg_temp.own() || '/1.png', 'kudos-images', 'a .png name'),
               (pg_temp.own() || '/1.jpeg', 'kudos-images', 'a .jpeg name'),
               ('x/1.jpg', 'kudos-images', 'a folder that is not a uuid'),
               (repeat('-', 36) || '/1.jpg', 'kudos-images', '36 dashes (passes the name pattern, not a uuid: refused, no cast error)'),
               (pg_temp.own() || '/a/1.jpg', 'kudos-images', 'a nested path'),
               (upper(pg_temp.own()) || '/3.jpg', 'kudos-images', 'an upper-case folder'),
               (md5('no-such-kudos')::uuid || '/1.jpg', 'kudos-images', 'the folder of an unknown Kudos'),
               (pg_temp.own() || '/3.jpg', 'pgtap-upload-other', 'another bucket')) v (name, bucket, label);
select throws_ok(pg_temp.upload_sql(pg_temp.own() || '/1.jpg'), '23505', null,
  'uploading <own kudos>/1.jpg again fails: no overwrite');
select pg_temp.claims('nobody@example.invalid', 'nguyen.hoang.linh@example.invalid');
select throws_ok(pg_temp.upload_sql(pg_temp.own() || '/3.jpg'), '42501', null,
  'an account matching no sunner cannot upload, a sender''s email in user_metadata does not help');
select pg_temp.claims(null);
select throws_ok(pg_temp.upload_sql(pg_temp.own() || '/3.jpg'), '42501', null, 'no email claim: cannot upload');
-- No UPDATE / DELETE policy: both match no row (the delete guard trigger is switched off to reach RLS).
select pg_temp.claims('nguyen.hoang.linh@example.invalid');
select is_empty(format($$ update storage.objects set name = %L where bucket_id = 'kudos-images' and name = %L returning id $$,
                       pg_temp.own() || '/4.jpg', pg_temp.own() || '/1.jpg'), 'linh cannot UPDATE (rename) her own object');
select set_config('storage.allow_delete_query', 'true', true);
select is_empty(format($$ delete from storage.objects where bucket_id = 'kudos-images' and name like %L returning id $$,
                       pg_temp.own() || '/%'), 'linh cannot DELETE her own objects');

-- ── is_kudos_sender (§ 5.3 q3): true only for the caller's own Kudos; one answer for garbage, unknown and foreign ──
select is(pg_temp.rows_json(format('select public.is_kudos_sender(%L) as ok', v.folder)),
          jsonb_build_array(jsonb_build_object('ok', v.ok)), v.label)
  from (values (pg_temp.own(), true, 'is_kudos_sender: own Kudos -> true'),
               (pg_temp.foreign_k(), false, 'is_kudos_sender: a Kudos of another sender -> false'),
               (md5('no-such-kudos')::uuid::text, false, 'is_kudos_sender: an unknown id -> false (no existence leak)'),
               ('x', false, 'is_kudos_sender: non-uuid text -> false'),
               ('', false, 'is_kudos_sender: empty text -> false'),
               (repeat('-', 36), false, 'is_kudos_sender: 36 dashes -> false, no cast error'),
               (null, false, 'is_kudos_sender: NULL -> false')) v (folder, ok, label);
select pg_temp.claims(null);
select is(pg_temp.rows_json(format('select public.is_kudos_sender(%L) as ok', pg_temp.own())), '[{"ok": false}]'::jsonb,
  'is_kudos_sender: no email claim -> false even for the own Kudos');
select set_config('request.jwt.claims', '{"role":"authenticated","email":"nguyen.hoang.linh@example.invalid","is_anonymous":true}', true);
select is(pg_temp.rows_json(format('select public.is_kudos_sender(%L) as ok', pg_temp.own())), '[{"ok": false}]'::jsonb,
  'is_kudos_sender: an anonymous-sign-in JWT -> false even with the sender''s email (record_kudos_images and uploads follow)');

-- ── record_kudos_images (SC-007, BR-028): fixtures as owner, refusals as linh, nothing written by a refusal ──
reset role;
select is(pg_temp.rows_json(format($$ select name from storage.objects where bucket_id = 'kudos-images' and name like %L
                                        order by name $$, pg_temp.own() || '/%')),
  jsonb_build_array(jsonb_build_object('name', pg_temp.own() || '/1.jpg'), jsonb_build_object('name', pg_temp.own() || '/2.jpg')),
  'linh''s two uploads are still there, not renamed or deleted');
-- on conflict do nothing: a broken upload policy that let one of these through still fails as assertions, not an abort.
insert into storage.objects (bucket_id, name) values ('kudos-images', pg_temp.own() || '/6.jpg'),
  ('kudos-images', pg_temp.foreign_k() || '/1.jpg'), ('pgtap-upload-other', pg_temp.own() || '/4.jpg') on conflict do nothing;
set local role authenticated;
select pg_temp.claims('nguyen.hoang.linh@example.invalid');
select throws_ok(pg_temp.record_sql(v.kudos, v.paths), 'P0001', 'invalid_image_path', 'record_kudos_images refuses ' || v.label)
  from (values (pg_temp.foreign_k()::uuid, array[pg_temp.foreign_k() || '/1.jpg'], 'a Kudos sent by someone else'),
               (md5('no-such-kudos')::uuid, array[md5('no-such-kudos')::uuid || '/1.jpg'], 'an unknown Kudos'),
               (null::uuid, array[pg_temp.own() || '/1.jpg'], 'a NULL Kudos id'),
               (pg_temp.own()::uuid, array[pg_temp.foreign_k() || '/1.jpg'], 'a path in another Kudos'' folder'),
               (pg_temp.own()::uuid, array[pg_temp.own() || '/1.png'], 'a .png path'),
               (pg_temp.own()::uuid, array[pg_temp.own() || '/01.jpg'], 'a name that is not <1..5>.jpg'),
               (pg_temp.own()::uuid, array['1.jpg'], 'a path without the Kudos folder'),
               (pg_temp.own()::uuid, array[pg_temp.own() || '/6.jpg'], 'position 6, even with the object present'),
               (pg_temp.own()::uuid, array[pg_temp.own() || '/3.jpg'], 'a path with no object'),
               (pg_temp.own()::uuid, array[pg_temp.own() || '/4.jpg'], 'a path whose object is in another bucket'),
               (pg_temp.own()::uuid, array[pg_temp.own() || '/1.jpg', pg_temp.own() || '/1.jpg'], 'the same position twice'),
               (pg_temp.own()::uuid, array[pg_temp.own() || '/1.jpg', pg_temp.own() || '/3.jpg'], 'a call with one missing object'),
               (pg_temp.own()::uuid, array[null::text], 'a NULL path'),
               (pg_temp.own()::uuid, null::text[], 'a NULL path array')) v (kudos, paths, label);
select pg_temp.claims('huynh.duong.xuan@example.invalid');
select throws_ok(pg_temp.record_sql(pg_temp.own()::uuid, array[pg_temp.own() || '/1.jpg']), 'P0001', 'invalid_image_path',
  'another sunner cannot record images for linh''s Kudos');
select pg_temp.claims('nobody@example.invalid', 'nguyen.hoang.linh@example.invalid');
select throws_ok(pg_temp.record_sql(pg_temp.own()::uuid, array[pg_temp.own() || '/1.jpg']), 'P0001', 'invalid_image_path',
  'an account matching no sunner cannot record images, user_metadata does not help');
reset role;
select is_empty(format($$ select position from public.kudos_images where kudos_id = %L $$, pg_temp.own()),
  'no refused call wrote a kudos_images row (all or nothing)');

-- ── record_kudos_images: the accepted call, then a position already recorded ──
set local role authenticated;
select pg_temp.claims('Nguyen.Hoang.Linh@example.invalid');
select lives_ok(pg_temp.record_sql(pg_temp.own()::uuid, array[pg_temp.own() || '/2.jpg', pg_temp.own() || '/1.jpg']),
  'linh records her two uploaded images (any order)');
select lives_ok(pg_temp.record_sql(pg_temp.own()::uuid, '{}'::text[]), 'an empty path list for her own Kudos writes nothing and succeeds');
select throws_ok(pg_temp.record_sql(pg_temp.own()::uuid, array[pg_temp.own() || '/1.jpg']), '23505', null,
  'recording a position that already has a row fails (PK)');
reset role;
select is(pg_temp.rows_json(format($$ select position, storage_path from public.kudos_images where kudos_id = %L order by position $$,
                                   pg_temp.own())),
  jsonb_build_array(jsonb_build_object('position', 1, 'storage_path', pg_temp.own() || '/1.jpg'),
                    jsonb_build_object('position', 2, 'storage_path', pg_temp.own() || '/2.jpg')),
  'two kudos_images rows, positions taken from the names');

-- ── anon: no EXECUTE on either function, no upload (SC-001) ──
set local role anon;
select set_config('request.jwt.claims', '{"role":"anon"}', true);
select throws_ok(v.sql, '42501', v.msg, v.label)
  from (values (pg_temp.record_sql(pg_temp.own()::uuid, array[pg_temp.own() || '/3.jpg']),
                'permission denied for function record_kudos_images', 'anon cannot call record_kudos_images'),
               (format('select public.is_kudos_sender(%L)', pg_temp.own()),
                'permission denied for function is_kudos_sender', 'anon cannot call is_kudos_sender'),
               (pg_temp.upload_sql(pg_temp.own() || '/3.jpg'), null, 'anon cannot upload into kudos-images')) v (sql, msg, label);

select * from finish();
rollback;
