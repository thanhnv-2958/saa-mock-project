-- F005_KudosBoard · A0 (FR-008, BR-012, ALG-004), A18, RISK-09: index for the All Kudos screen.
-- The screen reads kudos_feed ordered `created_at DESC, id ASC`, 10 rows a page, and pages with a keyset predicate
-- (created_at < t or (created_at = t and id > i)); this index is that exact order, so the first page is a forward index
-- scan + LIMIT 10 with no sort. Postgres cannot use that OR as an index start bound, so deep pages rely on the client
-- also sending the redundant `created_at <= t` bound next to the OR (it becomes the Index Cond); without it a deep page
-- filters rows from the top of the index instead of seeking.
-- Index only: no column, view, grant or RLS change (kudos stays closed to anon/authenticated).
-- Plain CREATE INDEX (runs in the migration transaction, locks writes while it builds): fine for the seed-sized table;
-- on a large production table run `create index concurrently ...` by hand outside a transaction instead.
--
-- Down path (no down migration is shipped; reads stay correct, only slower), then delete this version from
-- supabase_migrations.schema_migrations:
--   drop index if exists public.kudos_created_at_id_idx;

create index if not exists kudos_created_at_id_idx on public.kudos (created_at desc, id);
