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
supabase db reset                    # recreate the DB, re-apply supabase/migrations, then load seed.sql and seed_kudos.sql
supabase migration up                # apply only new migrations to a DB that is already seeded (keeps its rows)
supabase test db                     # 328 pgTAP tests in supabase/tests/database (see Tests below)
supabase stop                        # stop the stack (data is kept)
```

After editing `supabase/config.jsonc` or `.env`, run `supabase stop && supabase start`.

## Data tables

Home and Awards read three tables in the `public` schema. Migrations in `supabase/migrations/` create them; their
rows come from `supabase/seed.sql`. The app never writes these three; its only write path is the Kudos hearts
(see Kudos data below).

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

## Kudos data (F005, F006)

The Kudos tab reads through five views and writes only its own hearts. Migrations create the tables empty; their rows
come from `supabase/seed_kudos.sql`, which `supabase db reset` loads after `seed.sql` (order set in `config.jsonc`
`db.seed.sql_paths`). Ids are `md5('kudos-seed:<kind>:<key>')::uuid`, so every reset gives the same ids.

| Table | Feature | Client access (`authenticated`; `anon` gets nothing anywhere) | Seed rows |
|---|---|---|---|
| `sunners` | F005 | None (holds `email`) | 9, each with an `@example.invalid` email |
| `kudos`, `kudos_hashtags`, `secret_boxes` | F005 | None | 388 kudos; 12 opened boxes, 6 unopened |
| `hashtags` | F005 | `SELECT` every row (not personal data) | 10 (`WASSHOI` is on no kudos) |
| `special_days` | F006 | None | One past day, 2025-10-30 (never "today") |
| `kudos_hearts` | F006 | `SELECT`, `INSERT`, `DELETE` of its own rows (`user_id = auth.uid()`); no `UPDATE` | 29 |

Read views (`20261209201000_create_kudos_read_views.sql`). They run with their owner's rights
(`security_invoker = false`), so counts see every heart while the base tables stay closed. `SELECT` is granted to
`authenticated` only.

| View | Columns | Notes |
|---|---|---|
| `kudos_feed` | `id`, `sender_id`, `receiver_id`, `title`, `content`, `created_at`, `sender_`/`receiver_` `name`, `department`, `title_badge`, `kudos_received`, `hashtag_ids` uuid[], `hashtags` jsonb, `hearts_count`, `hearted_by_me`, `sent_by_me` | One row per kudos. Filter with `hashtag_ids=cs.{<id>}` and `receiver_department=eq.<code>` |
| `kudos_spotlight_receivers` | `receiver_id`, `receiver_name`, `kudos_count`, `last_kudos_at` | One row per receiver |
| `kudos_my_stats` | `kudos_received`, `kudos_sent`, `hearts_received`, `boxes_opened`, `boxes_unopened`, `is_special_day` | Always exactly one row: zeros when the JWT email matches no sunner |
| `kudos_recent_gifts` | `opened_at`, `gift_name_vn`/`_en`/`_ja`, `sunner_name` | Opened boxes only |
| `kudos_filter_departments` | `department_code` | Each sunner department once |

- No view returns `email` or `user_id`. Every view column is readable by any signed-in Google account, so adding or
  renaming one is a security decision: change `plans/261209-1000-kudos-screen/integration-contract.md` § 3 and the
  exact column list in `kudos_views_privacy.test.sql` with it. Supabase's linter reports these as "security definer
  view"; that warning is accepted.
- The caller is the request's JWT, not the database role: `hearted_by_me` compares `auth.uid()`, and `sent_by_me` and
  `kudos_my_stats` match `lower(sunners.email)` to the top-level `email` claim (never `user_metadata`).
- `hearts_count` counts people (the number on the card and the Highlight rank). `hearts_received` adds up weights
  (1, or 2 on a special day) of the hearts on the kudos the caller sent. `is_special_day` is the heart trigger's rule
  (today in Asia/Ho_Chi_Minh is in `special_days`), written out inside the view: a function called in a view runs with
  the caller's rights, and clients cannot execute `kudos_heart_weight_for`.
- The only client write is a heart: `POST kudos_hearts {"kudos_id": "<id>"}` and `DELETE kudos_hearts?kudos_id=eq.<id>`.
  The BEFORE INSERT trigger sets `weight` and `created_at` (client values are overwritten) and refuses a heart on your
  own kudos (`P0001 cannot heart own kudos`). A second heart fails `23505`, and another user's `user_id` fails `42501`.
- The seed adds 9 auth accounts (one per sunner, same email, fixed ids, no password, no identity) as heart givers.
  Nobody can sign in as them. Their four token columns are `''` because GoTrue's user listing fails on NULL.
- Never load `seed_kudos.sql` outside the local stack: it inserts passwordless `auth.users`. Do not run
  `supabase db push --include-seed` and do not use it on Supabase preview branches.
- Hosted checklist: keep the email auth provider DISABLED (heart identity and `kudos_my_stats` trust the top-level
  JWT `email` claim; a later guard on `app_metadata.provider = 'google'` is an option), and add
  `create index on public.kudos (created_at desc, id)` before the board grows (the feed orders by `created_at`
  and Highlight counts hearts for every row). Full list: `docs/system/architecture.md` § 4.
- To call the views by hand, get a session for a seeded account: `POST /auth/v1/admin/generate_link`
  `{"type":"magiclink","email":"<seed email>"}` with the secret key, then `POST /auth/v1/verify`
  `{"type":"magiclink","token_hash":"<hashed_token>"}` with the publishable key. Use the returned `access_token` as the
  bearer. With the publishable key alone, every Kudos view returns 401.

## Tests

`supabase test db` runs 328 pgTAP tests. They read the seed rows, so run `supabase db reset` first on a fresh stack.

- Home and Awards (108): `event_rls.test.sql` (23), `awards_rls.test.sql` (36) and `award_prizes_rls.test.sql` (33)
  check the columns, FK, policies, grants, blocked writes, the single `event` row, the seed content (quantities,
  prizes, description line breaks) and the quantity/amount constraints. `vn_text_not_blank.test.sql` (16) checks the
  blank-text constraints.
- Kudos (209): `kudos_base_tables.test.sql` (67) checks the closed base tables and the seed shape.
  `kudos_hearts_rls.test.sql` (60) and `kudos_hearts_seed_and_day_boundary.test.sql` (12) check the own-row hearts,
  the trigger, the heart seed and the midnight boundary. `kudos_views_privacy.test.sql` (45) checks the view
  contract: exact columns, no `email`/`user_id`, owner rights, grants, anon refused, and caller flags under two JWTs.
  `kudos_views_feed_and_stats.test.sql` (25) checks view content: Highlight order and ties, filters, Spotlight,
  stats, the weighted heart sum, special day and gifts.
- All Kudos paging (11): `kudos_feed_keyset_index.test.sql` checks the `kudos_created_at_id_idx` index (added by
  `20261211091500_add_kudos_created_at_id_index.sql`, `kudos(created_at desc, id)`, index only: no column, view, grant
  or RLS change), that the read order `created_at desc, id` is served from it without a sort, that a cursor query
  with the redundant `created_at <= t` bound gets an Index Cond on it, and that a keyset walk through `kudos_feed`
  returns every row exactly once, including ties on `created_at` across a page boundary and a Kudos created mid-walk.
  The plan checks run on `kudos`, not on the `kudos_feed` view. The migration uses a plain `create index`, which locks
  writes while it builds: fine at seed size; on a large table create it with `create index concurrently` by hand.
