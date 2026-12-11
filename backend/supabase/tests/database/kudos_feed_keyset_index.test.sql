-- F005_KudosBoard · A0, A18 (FR-008, BR-012, ALG-004), SC-013, RISK-09: the All Kudos screen reads kudos_feed with
-- order created_at DESC, id ASC, 10 per page, and pages with a keyset predicate (not OFFSET):
--   created_at < t or (created_at = t and id > i)      -- t sent as UTC with micro-seconds, i = last id of the page
-- Proves (1) index kudos(created_at DESC, id) exists with that exact shape and the planner serves the read order from it
-- without a sort, (2) the keyset walk visits every row exactly once in the full-sort order, with ties that straddle a
-- page boundary, (3) a Kudos created between two pages neither shifts nor duplicates anything. Views/grants/RLS are not
-- touched by the migration: kudos_views_privacy.test.sql and kudos_views_feed_and_stats.test.sql stay the owners.
-- Needs the seed rows: run `supabase db reset && supabase test db`. Everything here is rolled back.
begin;
create extension if not exists pgtap with schema extensions;

select plan(11);

-- ── Index shape ──
select has_index('public', 'kudos', 'kudos_created_at_id_idx', 'kudos_created_at_id_idx exists on public.kudos');
select is((select indexdef from pg_indexes where schemaname = 'public' and tablename = 'kudos' and indexname = 'kudos_created_at_id_idx'),
  'CREATE INDEX kudos_created_at_id_idx ON public.kudos USING btree (created_at DESC, id)',
  'the index is a plain btree on (created_at DESC, id): the read order, nothing else');
select is((select array_agg(indexname::text order by indexname::text) from pg_indexes where schemaname = 'public' and tablename = 'kudos'),
  array['kudos_created_at_id_idx', 'kudos_pkey', 'kudos_receiver_id_idx', 'kudos_sender_id_idx'],
  'kudos has its pk, the two FK indexes and this one; no other index added');

-- Plan: with sequential and bitmap scans off the only way to avoid a Sort is an ordered index scan (a table this small
-- would otherwise always seq-scan, so the test forces the planner to show what the index can serve).
create function pg_temp.kudos_plan(q text) returns text language plpgsql
  set enable_seqscan = off set enable_bitmapscan = off as $$
declare line text; plan text := '';
begin
  for line in execute 'explain (costs off) ' || q loop
    plan := plan || line || E'\n';
  end loop;
  return plan;
end $$;
select ok(pg_temp.kudos_plan('select id from public.kudos order by created_at desc, id limit 10') ~ 'Index (Only )?Scan using kudos_created_at_id_idx on kudos'
          and pg_temp.kudos_plan('select id from public.kudos order by created_at desc, id limit 10') !~ 'Sort',
  'ORDER BY created_at DESC, id LIMIT 10 is a forward scan of kudos_created_at_id_idx, no Sort');
-- Cursor page, as the app sends it: redundant `created_at <= t` next to the keyset OR. The bound must show up as an
-- Index Cond on the index (the OR alone would be a plain Filter).
select ok(pg_temp.kudos_plan(format(
    $q$select id from public.kudos
        where created_at <= %L::timestamptz
          and (created_at < %L::timestamptz or (created_at = %L::timestamptz and id > %L::uuid))
        order by created_at desc, id limit 10$q$,
    (select created_at from public.kudos order by created_at desc, id offset 100 limit 1),
    (select created_at from public.kudos order by created_at desc, id offset 100 limit 1),
    (select created_at from public.kudos order by created_at desc, id offset 100 limit 1),
    (select id from public.kudos order by created_at desc, id offset 100 limit 1)))
      ~ 'Scan using kudos_created_at_id_idx on kudos\s+Index Cond: \(created_at <= ',
  'a cursor page (created_at <= t plus the keyset OR) gets an Index Cond on kudos_created_at_id_idx');

-- ── Keyset walk with ties ──
-- 25 kudos in 2100 (newer than every seed row, so they are the first 25): 9 share created_at A, 8 share B, 8 share C
-- (micro-second values), so a page boundary (10, 20) falls inside a group of equal timestamps.
insert into public.kudos (id, sender_id, receiver_id, content, created_at)
select md5('keyset:' || n)::uuid, md5('kudos-seed:sunner:xuan')::uuid, md5('kudos-seed:sunner:linh')::uuid, 'keyset ' || n,
       case when n <= 9 then timestamptz '2100-01-03 00:00:00.123456+00'
            when n <= 17 then timestamptz '2100-01-02 00:00:00.123456+00'
            else timestamptz '2100-01-01 00:00:00.123456+00' end
  from generate_series(1, 25) n;

create temp table keyset_expected as
  select row_number() over (order by created_at desc, id) as rn, id from public.kudos;
create temp table keyset_walk (page int, pos int, id uuid, created_at timestamptz);

-- The app's loop: page 1 has no cursor; the next page starts strictly after the last row (time as UTC text with
-- micro-seconds, id). After page 1 a newer Kudos appears (someone sends one while the user scrolls).
do $$
declare
  cur_ts text; cur_id uuid; pg int := 0; got int;
begin
  loop
    pg := pg + 1;
    insert into keyset_walk (page, pos, id, created_at)
    select pg, row_number() over (order by p.created_at desc, p.id), p.id, p.created_at
      from (select f.id, f.created_at from public.kudos_feed f
             where cur_ts is null or (f.created_at <= cur_ts::timestamptz
                and (f.created_at < cur_ts::timestamptz or (f.created_at = cur_ts::timestamptz and f.id > cur_id)))
             order by f.created_at desc, f.id limit 10) p;
    get diagnostics got = row_count;
    exit when got < 10;
    select to_char(w.created_at at time zone 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.US"Z"'), w.id into cur_ts, cur_id
      from keyset_walk w where w.page = pg order by w.pos desc limit 1;
    if pg = 1 then
      insert into public.kudos (id, sender_id, receiver_id, content, created_at)
      values (md5('keyset:newer')::uuid, md5('kudos-seed:sunner:xuan')::uuid, md5('kudos-seed:sunner:linh')::uuid,
              'keyset newer', timestamptz '2100-01-04 00:00:00.000001+00');
    end if;
  end loop;
end $$;

select results_eq($$ select id from keyset_walk where id <> md5('keyset:newer')::uuid order by page, pos $$,
  $$ select id from keyset_expected order by rn $$,
  'the walk returns every row once, in the full created_at DESC, id order of the snapshot taken before it started');
select results_eq($$ select count(*)::int, count(distinct id)::int from keyset_walk $$,
  $$ select count(*)::int, count(*)::int from keyset_expected $$,
  'no duplicate and no gap: every row of the snapshot, each seen once');
select results_eq($$ select page, count(*)::int from keyset_walk group by page having count(*) <> 10 order by page $$,
  $$ select (count(*) / 10 + 1)::int, (count(*) % 10)::int from keyset_expected $$,
  'every page has 10 rows; only the last is short, which ends the list');
select ok((select bool_and(a.created_at = b.created_at)
             from keyset_walk a join keyset_walk b on b.page = a.page + 1 and b.pos = 1
            where a.pos = 10 and a.page in (1, 2)),
  'ties straddle the page 1/2 and 2/3 boundaries (same created_at on both sides) and still no row is lost or repeated');
select is((select count(*)::int from keyset_walk where id = md5('keyset:newer')::uuid), 0,
  'a Kudos created after page 1 does not enter the later pages (no shift, no duplicate)');
select is((select id from public.kudos_feed order by created_at desc, id limit 1), md5('keyset:newer')::uuid,
  'a pull-to-refresh (page 1 again) shows that newer Kudos first');

select * from finish();
rollback;
