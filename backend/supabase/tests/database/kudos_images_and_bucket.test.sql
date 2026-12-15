-- F005_KudosBoard · A0 (FR-009, FR-010, FR-011, FR-601), SC-014: the Kudo detail data. kudos.is_anonymous /
-- anonymous_name and their CHECK (D043), the kudos_images table (0..5 ordered images, RLS read for authenticated), the
-- private Storage bucket kudos-images with its single SELECT policy, and the seed the detail screen is checked against
-- (newest three Kudos: 5, 1, 0 images; the third is anonymous). Anonymity in kudos_feed: kudos_feed_anonymity.test.sql.
-- The storage checks insert their own storage.objects rows (rolled back), so they never depend on how the seed files
-- reach the bucket. Needs the seed rows: run `supabase db reset && supabase test db` from backend/.
begin;
create extension if not exists pgtap with schema extensions;

select plan(41);

-- Rows of a query as one jsonb array, or {"error": ...} when it fails: checks on objects this plan adds fail as
-- assertions (not as an abort of the whole file) on a database that does not have them yet.
create function pg_temp.rows_json(query text) returns jsonb language plpgsql as $f$
declare result jsonb;
begin
  execute format('select coalesce(jsonb_agg(to_jsonb(q)), ''[]''::jsonb) from (%s) q', query) into result;
  return result;
exception when others then
  return jsonb_build_object('error', sqlstate || ' ' || sqlerrm);
end $f$;

-- ── Seed (FR-011): the detail screen's cases on the three newest Kudos, no scrolling needed ──
select is(pg_temp.rows_json($$ select (select count(*) from public.kudos_images i where i.kudos_id = k.id)::int as images,
                                     k.is_anonymous, k.anonymous_name
                                from public.kudos k order by k.created_at desc, k.id limit 3 $$),
  '[{"images": 5, "is_anonymous": false, "anonymous_name": null},
    {"images": 1, "is_anonymous": false, "anonymous_name": null},
    {"images": 0, "is_anonymous": true, "anonymous_name": "Anh Hùng Xạ Điêu"}]'::jsonb,
  'seed: the newest Kudos has 5 images, the 2nd 1, the 3rd none and an anonymous sender (Figma 6885:10194)');
select is(pg_temp.rows_json($$ select count(*)::int as images,
                                     count(*) filter (where storage_path !~ ('^' || kudos_id || '/' || position || '\.(jpg|png)$'))::int as bad_paths
                                from public.kudos_images $$),
  '[{"images": 6, "bad_paths": 0}]'::jsonb,
  'seed: 6 images, every storage_path is <kudos_id>/<position>.<jpg|png> (no sender data in a path, RISK-11)');

-- ── kudos: anonymity columns and CHECK (FR-009, D043) ──
select results_eq(
  $$ select column_name::text collate "default", data_type::text collate "default", is_nullable::text collate "default",
            column_default::text collate "default"
       from information_schema.columns
      where table_schema = 'public' and table_name = 'kudos' and column_name in ('is_anonymous', 'anonymous_name')
      order by ordinal_position $$,
  $$ values ('is_anonymous', 'boolean', 'NO', 'false'), ('anonymous_name', 'text', 'YES', null) $$,
  'kudos.is_anonymous boolean NOT NULL DEFAULT false, kudos.anonymous_name text nullable');

-- A fixture kudos (2000, older than every seed row, so the seed checks above stay about the seed).
select set_config('kudos_test.k', md5('kudos-images-test:kudos')::uuid::text, true);
select lives_ok(
  $$ insert into public.kudos (id, sender_id, receiver_id, content, created_at)
     values (current_setting('kudos_test.k')::uuid, md5('kudos-seed:sunner:linh')::uuid, md5('kudos-seed:sunner:quy')::uuid,
             'Cảm ơn', '2000-01-01') $$,
  'a kudos inserted without the new columns is accepted');
select is(pg_temp.rows_json($$ select is_anonymous, anonymous_name from public.kudos where id = current_setting('kudos_test.k')::uuid $$),
  '[{"is_anonymous": false, "anonymous_name": null}]'::jsonb, 'it is not anonymous and has no anonymous_name');

select throws_ok(
  format($$ insert into public.kudos (sender_id, receiver_id, content, created_at, is_anonymous, anonymous_name)
            values (md5('kudos-seed:sunner:linh')::uuid, md5('kudos-seed:sunner:quy')::uuid, 'Cảm ơn', '2000-01-01', true, %L) $$, v.name),
  '23514', null, format('an anonymous kudos with anonymous_name %s is rejected', v.label))
  from (values (null::text, 'null'), ('   ', 'of spaces only'), (E'\t\n', 'of tab/newline only'),
               (repeat('Ằ', 51), 'of 51 characters')) v (name, label);
select lives_ok(
  $$ insert into public.kudos (sender_id, receiver_id, content, created_at, is_anonymous, anonymous_name)
     values (md5('kudos-seed:sunner:linh')::uuid, md5('kudos-seed:sunner:quy')::uuid, 'Cảm ơn', '2000-01-01', true,
             repeat('Ằ', 50)) $$,
  'an anonymous kudos with a 50-character anonymous_name (counted in characters, not bytes) is accepted');

-- ── kudos_images: shape (FR-010) ──
select has_table('public', 'kudos_images', 'public.kudos_images exists');
select results_eq(
  $$ select column_name::text collate "default", data_type::text collate "default", is_nullable::text collate "default"
       from information_schema.columns where table_schema = 'public' and table_name = 'kudos_images' order by ordinal_position $$,
  $$ values ('kudos_id', 'uuid', 'NO'), ('position', 'smallint', 'NO'), ('storage_path', 'text', 'NO') $$,
  'kudos_images columns: kudos_id uuid, position smallint, storage_path text, all NOT NULL');
select col_is_pk('public', 'kudos_images', array['kudos_id', 'position'], 'kudos_images PK is (kudos_id, position)');
select results_eq(
  $$ select a.attname::text collate "default", r.relname::text collate "default", c.confdeltype::text collate "default"
       from pg_constraint c
       join pg_class t on t.oid = c.conrelid
       join pg_class r on r.oid = c.confrelid
       join pg_attribute a on a.attrelid = c.conrelid and a.attnum = c.conkey[1]
      where c.contype = 'f' and t.relnamespace = 'public'::regnamespace and t.relname = 'kudos_images' $$,
  $$ values ('kudos_id', 'kudos', 'c') $$,
  'kudos_images has one FK: kudos_id -> kudos, on delete cascade');

select lives_ok(
  $$ insert into public.kudos_images (kudos_id, position, storage_path)
     select current_setting('kudos_test.k')::uuid, p, current_setting('kudos_test.k') || '/' || p || '.jpg'
       from generate_series(1, 5) p $$,
  'a kudos takes images at positions 1..5');
select throws_ok(
  format($$ insert into public.kudos_images (kudos_id, position, storage_path)
            values (current_setting('kudos_test.k')::uuid, %s, %L) $$, v.position, v.path),
  v.code, null, v.label)
  from (values (0, 'x/0.jpg', '23514', 'position 0 is rejected'),
               (6, 'x/6.jpg', '23514', 'position 6 is rejected (at most 5 images per kudos)'),
               (1, 'x/1.jpg', '23505', 'a second image at the same position is rejected'),
               (2, E' \t', '23514', 'a blank storage_path is rejected')) v (position, path, code, label);
select lives_ok($$ delete from public.kudos where id = current_setting('kudos_test.k')::uuid $$, 'deleting the kudos succeeds');
select is(pg_temp.rows_json($$ select count(*)::int as images from public.kudos_images where kudos_id = current_setting('kudos_test.k')::uuid $$),
  '[{"images": 0}]'::jsonb, 'its images are gone with it (on delete cascade)');

-- ── kudos_images: RLS + grants (FR-601) ──
select results_eq($$ select relrowsecurity from pg_class where relnamespace = 'public'::regnamespace and relname = 'kudos_images' $$,
  $$ values (true) $$, 'RLS is enabled on kudos_images');
select policies_are('public', 'kudos_images', array['kudos_images_select_authenticated'], 'kudos_images has only the read policy');
select policy_cmd_is('public', 'kudos_images', 'kudos_images_select_authenticated', 'select', 'the policy covers SELECT only');
select policy_roles_are('public', 'kudos_images', 'kudos_images_select_authenticated', array['authenticated'],
  'the policy is for authenticated only');
select table_privs_are('public', 'kudos_images', 'anon', array[]::text[], 'anon holds no privilege on kudos_images');
select table_privs_are('public', 'kudos_images', 'authenticated', array['SELECT'], 'authenticated holds only SELECT on kudos_images');

-- ── Storage: private bucket, one SELECT policy for authenticated (FR-010, FR-601) ──
select results_eq($$ select id, name, public from storage.buckets where id = 'kudos-images' $$,
  $$ values ('kudos-images'::text, 'kudos-images'::text, false) $$, 'bucket kudos-images exists and is private');
-- A bucket that already exists as public (made by hand on a shared database) must come out private: the migration's
-- statement (§ 3) is run again over a public one. The statement below is a copy of it, keep the two in step.
update storage.buckets set public = true, allowed_mime_types = array['image/gif'] where id = 'kudos-images';
insert into storage.buckets (id, name, public, allowed_mime_types)
values ('kudos-images', 'kudos-images', false, array['image/jpeg', 'image/png'])
on conflict (id) do update
  set public = false, allowed_mime_types = excluded.allowed_mime_types;
select results_eq($$ select public, allowed_mime_types from storage.buckets where id = 'kudos-images' $$,
  $$ values (false, array['image/jpeg', 'image/png']::text[]) $$,
  'the bucket statement makes an existing public kudos-images bucket private again (public = false, image/jpeg + image/png only)');
select results_eq(
  $$ select policyname::text collate "default", cmd::text collate "default", roles::text collate "default"
       from pg_policies
      where schemaname = 'storage' and tablename = 'objects'
        and (policyname like 'kudos_images%' or concat(qual, with_check) like '%kudos-images%')
      order by policyname collate "C" $$,
  $$ values ('kudos_images_objects_insert_own_kudos', 'INSERT', '{authenticated}'),
            ('kudos_images_objects_select_authenticated', 'SELECT', '{authenticated}') $$,
  'storage.objects: kudos-images has the SELECT policy and the F007 own-Kudos INSERT policy, no UPDATE or DELETE policy');

-- Fixture (owner): one object in kudos-images and one in another private bucket. The bucket insert is a no-op once the
-- migration created kudos-images; it only lets the policy checks below fail as assertions on a database without it.
insert into storage.buckets (id, name, public) values ('kudos-images', 'kudos-images', false) on conflict (id) do nothing;
insert into storage.buckets (id, name, public) values ('pgtap-other', 'pgtap-other', false);
insert into storage.objects (bucket_id, name) values ('kudos-images', 'pgtap-probe/1.jpg'), ('pgtap-other', 'pgtap-probe/1.jpg');

-- ── anon: nothing ──
set local role anon;
select set_config('request.jwt.claims', '{"role":"anon"}', true);
select throws_ok($$ select kudos_id from public.kudos_images $$, '42501', 'permission denied for table kudos_images',
  'anon cannot read kudos_images');
select is_empty($$ select id from storage.objects where bucket_id = 'kudos-images' $$, 'anon sees no object in kudos-images');

-- ── authenticated: reads every image row and the bucket's objects; writes nothing ──
reset role;
set local role authenticated;
select set_config('request.jwt.claims',
  '{"sub":"00000000-0000-0000-0000-0000000000d1","role":"authenticated","email":"kudos.images.a@example.invalid"}', true);
select is(pg_temp.rows_json($$ select count(*)::int as images from public.kudos_images $$), '[{"images": 6}]'::jsonb,
  'authenticated reads every kudos_images row');
select throws_ok(v.sql, '42501', null, v.label)
  from (values ($$ insert into public.kudos_images (kudos_id, position, storage_path) values (md5('kudos-seed:kudos:3')::uuid, 1, 'x/1.jpg') $$,
                'authenticated cannot INSERT kudos_images'),
               ($$ update public.kudos_images set storage_path = 'x/1.jpg' $$, 'authenticated cannot UPDATE kudos_images'),
               ($$ delete from public.kudos_images $$, 'authenticated cannot DELETE kudos_images')) v (sql, label);
select results_eq($$ select bucket_id, name from storage.objects where name like 'pgtap-probe/%' $$,
  $$ values ('kudos-images'::text, 'pgtap-probe/1.jpg'::text) $$,
  'authenticated sees the kudos-images object, not the other bucket''s (policy scoped by bucket_id)');
select throws_ok($$ insert into storage.objects (bucket_id, name) values ('kudos-images', 'pgtap-probe/2.jpg') $$,
  '42501', null, 'authenticated cannot upload into kudos-images');
-- No UPDATE / DELETE policy: both statements match no row (the delete guard trigger is switched off to reach RLS).
select set_config('storage.allow_delete_query', 'true', true);
select lives_ok($$ update storage.objects set name = 'pgtap-probe/moved.jpg' where bucket_id = 'kudos-images' $$,
  'an authenticated UPDATE on kudos-images runs');
select lives_ok($$ delete from storage.objects where bucket_id = 'kudos-images' $$, 'an authenticated DELETE on kudos-images runs');
reset role;
select results_eq($$ select name from storage.objects where bucket_id = 'kudos-images' and name like 'pgtap-probe/%' $$,
  $$ values ('pgtap-probe/1.jpg'::text) $$, '... and neither changed nor removed the object (no write policy)');

select * from finish();
rollback;
