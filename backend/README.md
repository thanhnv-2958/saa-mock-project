# Backend — local Supabase

Local Supabase stack for the Android app. Sign-in is Google only (email/password is disabled), and
any Google account may sign in: there is no domain restriction. With no gate, every Google user
reaches Home, so an authorization layer is needed before the app holds real data.

## Before you start

1. Start OrbStack (or Docker Desktop) first.
2. The Supabase CLI calls `docker`. OrbStack does not put it on `PATH`, so add it in every shell:
   ```bash
   export PATH="/Applications/OrbStack.app/Contents/MacOS/xbin:$PATH"
   ```
3. Create the env file once, then put your Google **Web** client ID and secret in it:
   ```bash
   cp .env.example .env   # .env is gitignored; never commit real values
   ```
   Supabase CLI 3.4.0 reads `backend/.env` by itself. A variable already exported in your shell
   takes precedence over the file.

## Commands (run from `backend/`)

```bash
supabase start                       # start the stack; prints local URLs and keys
supabase status                      # show local URLs and keys again
supabase db reset                    # recreate the DB, re-apply supabase/migrations, then load supabase/seed.sql
supabase migration up                # apply only new migrations to a DB that is already seeded (keeps its rows)
supabase test db                     # 108 pgTAP tests in supabase/tests/database (see Tests below)
supabase stop                        # stop the stack (data is kept)
```

After editing `supabase/config.jsonc` or `.env`, run `supabase stop && supabase start`.

## Data tables

Home and Awards read three tables in the `public` schema. Migrations in `supabase/migrations/` create them; their
rows come from `supabase/seed.sql`. No table is written by the app.

| Table | Feature | Columns | Rows |
|---|---|---|---|
| `event` | F003 | `id` uuid, `start_time` timestamptz, `venue_*`, `livestream_note_*` | Exactly one (unique index `event_single_row`): SAA 2025, 2026-12-26 00:00 +07 |
| `awards` | F004 | `id` uuid, `sort_order` int (unique), `image_key`, `name_*`, `description_*`, `quantity` int (> 0), `quantity_unit_*` | Six awards, in `sort_order` |
| `award_prizes` | F004 | `id` uuid, `award_id` uuid (FK to `awards.id`, on delete cascade), `sort_order` int, `amount_vnd` bigint (> 0, whole VND), `note_*`; unique (`award_id`, `sort_order`) | Seven: one per award, two for Signature 2025 - Creator. An award with no row is valid |

- Text columns come in three languages: `_vn` is NOT NULL and must hold at least one non-whitespace character
  (CHECK constraints from `20261202120000_require_nonblank_vn_text.sql` and `20261203071125_add_award_quantity_and_prizes.sql`),
  `_en` and `_ja` may be null (the app falls back to VN).
  EN and JA seed text is a draft; `grep "pending native review" supabase/seed.sql` lists every row awaiting review.
- `description_*` may hold `\n` (line break) and `\n\n` (blank line) where the award's Figma render breaks; the
  Awards screen shows them, the Home card turns each run into one space.
- The app reads awards with their prizes in one request: `awards?select=*,award_prizes(*)&order=sort_order.asc&award_prizes.order=sort_order.asc`.
  The FK is what lets PostgREST embed `award_prizes`.
- `20261203071125_add_award_quantity_and_prizes.sql` also backfills a DB seeded before it (`supabase migration up`),
  so its award content is a second copy of `seed.sql`. Change both together; after a change, compare the rows you get
  from `migration up` on the old seed with the rows from `db reset`. No down migration is shipped: the manual down path
  (drop `award_prizes`, drop the new `awards` columns and constraints, restore the old Signature and MVP descriptions
  from git) is in the header comment of that migration file.
- Read-only access, two layers: RLS is on with a single `SELECT` policy for `authenticated` (no write policy), and the
  grants are `revoke all` then `grant select` for `anon` and `authenticated`. `anon` has the grant but no policy, so it
  reads 0 rows. Writes through the API fail. Supabase's default privileges grant ALL on every new `public` table to
  the API roles, so each new table needs its own `revoke all` + `grant select` (or the write policy it really needs).
- `seed.sql` is loaded only by `supabase db reset`, after the migrations. `supabase db push` to another project does not
  load it, so the tables would be empty there: the empty `event` table makes Home show its load-error popup, and the
  empty `awards` table shows the inline "no awards" text.
- Tests (108): `supabase/tests/database/event_rls.test.sql` (23), `awards_rls.test.sql` (36) and
  `award_prizes_rls.test.sql` (33) check the columns, FK, policies, grants, blocked writes, the single `event` row,
  the seed content (quantities, prizes, description line breaks) and the quantity/amount constraints;
  `vn_text_not_blank.test.sql` (16) checks the blank-text constraints. All four read the seed rows, so run
  `supabase db reset` first on a fresh stack.
