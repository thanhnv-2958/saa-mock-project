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
supabase db reset                    # recreate the DB, re-apply supabase/migrations, load seed.sql, seed_kudos.sql,
                                     # seed_kudos_detail.sql and seed_write_kudo.sql, then upload the Kudo seed images
                                     # into bucket kudos-images
supabase seed buckets                # re-upload the seed images only (DB rows untouched); see "Kudo images" below
supabase migration up                # apply only new migrations to a DB that is already seeded (keeps its rows)
supabase test db                     # 517 pgTAP tests in supabase/tests/database (see Tests below)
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

The Kudos tab reads through five views and writes its own hearts; the Write Kudo screen (F007) adds a sixth view and three functions (see "Write Kudo" below). Migrations create the tables empty; their rows
come from `supabase/seed_kudos.sql`, which `supabase db reset` loads after `seed.sql` (order set in `config.jsonc`
`db.seed.sql_paths`). Ids are `md5('kudos-seed:<kind>:<key>')::uuid`, so every reset gives the same ids.

| Table | Feature | Client access (`authenticated`; `anon` gets nothing anywhere) | Seed rows |
|---|---|---|---|
| `sunners` | F005 | None (holds `email`) | 9, each with an `@example.invalid` email |
| `kudos`, `kudos_hashtags`, `secret_boxes` | F005 | None | 388 kudos (one anonymous); 12 opened boxes, 6 unopened |
| `kudos_images` | F005 | `SELECT` every row; no direct write (rows only through `record_kudos_images`) | 6: five on the newest kudos, one on the second newest |
| `hashtags` | F005 | `SELECT` every row (not personal data) | 10 (`WASSHOI` is on no kudos) |
| `special_days` | F006 | None | One past day, 2025-10-30 (never "today") |
| `kudos_hearts` | F006 | `SELECT`, `INSERT`, `DELETE` of its own rows (`user_id = auth.uid()`); no `UPDATE` | 29 |

Read views (`20261209201000_create_kudos_read_views.sql`). They run with their owner's rights
(`security_invoker = false`), so counts see every heart while the base tables stay closed. `SELECT` is granted to
`authenticated` only.

| View | Columns | Notes |
|---|---|---|
| `kudos_feed` | `id`, `sender_id`, `receiver_id`, `title`, `content`, `created_at`, `sender_`/`receiver_` `name`, `department`, `title_badge`, `kudos_received`, `hashtag_ids` uuid[], `hashtags` jsonb, `hearts_count`, `hearted_by_me`, `sent_by_me`, `is_anonymous`, `anonymous_name` | One row per kudos. Filter with `hashtag_ids=cs.{<id>}` and `receiver_department=eq.<code>`. Anonymous kudos: every `sender_*` column is null |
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
- Direct client writes to a table: only hearts: `POST kudos_hearts {"kudos_id": "<id>"}` and `DELETE kudos_hearts?kudos_id=eq.<id>`. New kudos and images go through the Write Kudo functions below.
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
- Anonymous kudos (`20261212013450_add_kudos_anonymity_images_and_bucket.sql`): `kudos.is_anonymous` (default false)
  and `kudos.anonymous_name` (required when anonymous: not null, at least one non-whitespace character, at most 50
  characters; the CHECK does not forbid a name on a non-anonymous row, the view returns it only when anonymous). `kudos_feed` returns null in
  `sender_id`, `sender_name`, `sender_department`, `sender_title_badge` and `sender_kudos_received` for every caller,
  the sender included, and adds `is_anonymous` and `anonymous_name` (null when not anonymous). The other rules do not
  change: `sent_by_me` is still true for the sender, the trigger still refuses their own heart, and `kudos_my_stats`
  still counts the kudos and its hearts for them. Only `kudos_feed` carries sender identity, so only it masks.
- Deploy order (any shared or hosted database): an older app build cannot decode a masked anonymous `kudos_feed` row
  (`sender_id` and `sender_name` are null, and one invalid row fails the whole list), so ship the app build that handles
  it before, or together with, migration `20261212013450`. Local development is not affected. No down migration is
  shipped; the manual down steps are in the header of the migration file.
- Seed for the Kudo detail screen: `seed_kudos_detail.sql` (after `seed_kudos.sql`) inserts no kudos. It marks the
  third newest anonymous ("Anh Hùng Xạ Điêu") and gives the newest five images and the second newest one. The
  senders of those two are relied on by on-device E2E and pgTAP, so they stay named.

## Write Kudo (F007)

Migration `20261214015313_add_send_kudos_and_kudos_image_upload.sql`. Additive only: no table, column or seed change, so an older app build keeps working; the app build that sends kudos needs the migration first. No down migration (manual down steps are in the file header). Needs human sign-off before any non-local deploy. A second migration, `20261216064225_raise_kudos_content_raw_max_length.sql` (rich text and @mention), raises the content bound: see "Kudo rich text" below.

| Object | Rule |
|---|---|
| `kudos_title_max_length`, `kudos_content_max_length` (CHECKs on `kudos`) | `title` null or at most 100 characters, `content` at most 4000 raw characters (1000 until `20261216064225`, see "Kudo rich text"). The seed fits (longest title 13, content 194); a shared DB with a longer row stops the migration, nothing is truncated |
| `kudos_recipient_options` (view, owner rights) | `id`, `full_name`, `department_code` of every sunner except the caller. Returns rows only when the caller is itself a sunner: a Google account that matches no sunner reads `[]`. No `email`, no `user_id`. `SELECT` for `authenticated` only (it is auto-updatable, so the grant is what blocks writes). It does not check `is_anonymous` |
| `send_kudos(p_id, p_receiver_id, p_title, p_content, p_hashtag_ids, p_is_anonymous, p_anonymous_name)` returns the kudos id | `SECURITY DEFINER`, `search_path = ''`. Sender = the sunner whose `lower(email)` equals the top-level JWT `email` claim; never `user_metadata`, never a parameter. An anonymous-sign-in JWT (`is_anonymous` true) has no sender even with a sunner's email. Re-checks length (content: raw 4000 after `btrim`), 1..5 distinct hashtags, receiver is not the caller. Idempotent on `p_id` for the same sender; another sender's id is refused. Errors are `P0001` with a fixed message: `sender_not_found`, `invalid_kudos`, `kudos_id_unavailable` |
| `is_kudos_sender(p_folder)` | True only when the folder is the id of a kudos the caller sent; false for non-uuid text, unknown ids, other senders and anonymous-sign-in JWTs |
| `record_kudos_images(p_kudos_id, p_storage_paths)` | Takes full paths, each `<kudos_id>/<1..5>.jpg`, unique, with an existing `kudos-images` object; the position is read from the file name. Caller must pass `is_kudos_sender`. Any miss raises `P0001 invalid_image_path` and writes nothing |
| `kudos_images_objects_insert_own_kudos` (policy on `storage.objects`) | `INSERT` for `authenticated`: bucket `kudos-images`, name `<id>/<1..5>.jpg`, `is_kudos_sender(<id>)`. No UPDATE or DELETE policy, so an upload never overwrites. Orphan objects (upload ok, record step failed or timed out) are accepted in v1 |

`EXECUTE` on the three functions is revoked from `public` and `anon` and granted to `authenticated`. The identity rule trusts the JWT `email` claim, so the hosted project must keep the email auth provider and anonymous sign-ins OFF and Google as the only provider: see the pre-release checklist in `docs/system/permissions.md` § 3. Tests: `kudos_send_rpc.test.sql` (50), `kudos_recipient_options.test.sql` (16), `kudos_image_upload_policy.test.sql` (65).

### Kudo rich text (F007)

Migration `20261216064225_raise_kudos_content_raw_max_length.sql`. `kudos.content` now holds a Markdown subset (`**bold**`, `*italic*`, `~~strike~~`, `1. ` list, `[text](url)`, `> ` quote, mention `@[Full Name](sunner-uuid)`), so the stored string is longer than the text a reader sees. No table, column, view, grant or seed change.

| Object | Rule |
|---|---|
| `kudos_content_max_length` (CHECK on `kudos`) | Dropped and re-added in one `ALTER TABLE`: `char_length(content) <= 4000` (was 1000). Every existing row passed 1000, so it passes 4000. The validation scan holds an `ACCESS EXCLUSIVE` lock on `kudos` while it runs: fine at seed size. `title` and `anonymous_name` bounds do not change |
| `send_kudos` | Recreated with `CREATE OR REPLACE`, identical to `20261214015313` except the content bound `<= 1000` -> `<= 4000` (still counted after `btrim`). Same 7 parameters, return type, `SECURITY DEFINER`, `search_path = ''`, anonymous-JWT guard, fixed `P0001` messages. EXECUTE revoke/grant is re-asserted in the file |

The server treats `content` as an opaque string: it parses no Markdown and checks neither the visible length nor mentions. The 1000-character limit counts the text a reader sees (markers, list and quote prefixes and link addresses excluded, a mention counts as its name) and is enforced by the app only (`validateWriteKudo`); the database bounds the raw string.

Deploy order: a wider bound refuses nothing that was accepted, so the migration can ship before the app build that sends Markdown; that build needs it first (a raw content over 1000 would fail with `invalid_kudos`). Needs human sign-off before any non-local deploy (the maintainer signed off the change on 2026-12-16). No down migration is shipped; it can be reversed only while no row is longer than 1000 characters (steps in the file header).

Local data for trying the form on a device:
- `seed_write_kudo.sql` (loaded last by `supabase db reset`) adds 10 more `@example.invalid` sunners with no kudos, so the recipient picker has people to search; Spotlight, the board and the stats do not change.
- The picker and `send_kudos` answer sunners only, and a Google account you sign in with is not one. After signing in once on the device, run `docker exec -i supabase_db_backend psql -U postgres < backend/supabase/snippets/link-signed-in-accounts-to-sunners.sql` (from the repo root): it makes every non-anonymous local account without a sunner a sunner (`CEVC1`, name from the Google profile). Safe to rerun; a reset drops the link with the account, so sign in and run it again. Local stack only.
- `supabase test db` expects a freshly reset DB: a linked real account fails `kudos_base_tables` test 61 (seed emails are `@example.invalid` only), and hearts given while trying the app change the heart counts the seed tests read. Run `supabase db reset` before the tests.

## Kudo images (bucket `kudos-images`)

- The bucket is private. The migration creates it with an upsert (`on conflict (id) do update set public = false,
  allowed_mime_types = ...`, JPEG/PNG only), so a database built from migrations alone has it, and a `kudos-images`
  bucket that already exists as public is made private again. `config.jsonc` `storage.buckets.kudos-images` declares the same values plus
  `objects_path: ./seed-storage/kudos-images`. The two coexist: on a reset the CLI prints
  `Updating Storage bucket: kudos-images` (the row exists already), no error. It also sets the bucket's
  `file_size_limit` to the global 50 MiB.
- Reads: `GET /storage/v1/object/authenticated/kudos-images/<storage_path>` with
  `Authorization: Bearer <user access token>`. No `apikey` is needed (adding it does no harm). `storage_path` comes
  from `kudos_images` and is `<kudos_id>/<position>.jpg`, never sender data. Signed in: 200. No token, the anon role,
  a bad signature, a missing object or the public URL: HTTP 400 with the real status (403/404) in the JSON body.
  Delete with a user token fails (no DELETE or UPDATE policy). Upload is allowed only by the INSERT policy of the Write Kudo section. Evidence:
  `plans/261211-1648-kudo-detail-screen/reports/phase-02-storage-auth-check.md`.
- How the seed files get into the bucket (checked with CLI 3.4.0): `supabase db reset` uploads them by itself after
  the seed SQL (`Uploading: supabase/seed-storage/kudos-images/<kudos_id>/<n>.jpg => kudos-images/...`). `db reset`
  recreates the database, and with it the `storage.objects` rows, so nothing else is needed after a reset.
  `supabase seed buckets` uploads the same files again without touching the DB rows (upsert, safe to repeat): use it
  after adding a file to `seed-storage/` without a reset.
- The six files are the design's own image fill (Figma "[iOS] Sun*Kudos_View kudo" 6885:10128, image strip
  instances 6885:10169..6885:10173, which all show the same photo), exported, cropped of the tile's border and
  rounded corners, 800x800 JPEG (about 116 KB each). They are local sample data: do not upload them to a real project.
- Outside the local stack the migration gives an empty private bucket and its read policy. The only API write path is the Write Kudo upload policy below (`<kudos_id>/<1..5>.jpg` of a kudos the caller sent); the bucket has no `file_size_limit` of its own (the global 50 MiB applies).

## Tests

`supabase test db` runs 517 pgTAP tests. They read the seed rows, so run `supabase db reset` first on a fresh stack.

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
- Kudo detail (58): `kudos_images_and_bucket.test.sql` (41) checks the anonymity columns and their CHECK (null,
  blank, tab/newline and 51-character names refused, 50 accepted), `kudos_images` (shape, PK, positions 1..5, blank
  path, cascade, RLS, grants), the private bucket (and that the upsert turns a public, wider-MIME bucket back to private JPEG/PNG), its one SELECT
  policy scoped to the bucket, refused uploads and edits, and the seed (5/1/0 images and the anonymous kudos on the three newest, every path
  `<kudos_id>/<position>.jpg`). It inserts its own `storage.objects` rows, so it does not depend on the file upload.
  `kudos_feed_anonymity.test.sql` (17) checks that every `sender_*` column of an anonymous kudos is null under the
  sender's JWT and another account's, that `sent_by_me`, the self-heart refusal and `kudos_my_stats` still work for
  the sender, that filtering by the real sender finds nothing, and that the other four views have no sender column.
  The frozen column lists in `kudos_views_privacy.test.sql` and `kudos_base_tables.test.sql`, and the row-by-row
  comparison in `kudos_views_feed_and_stats.test.sql`, include the new columns and the masking.
- Write Kudo (131): `kudos_send_rpc.test.sql` (50) checks `send_kudos`: sender from the JWT email (case-insensitive, never `user_metadata`),
  refusal of non-sunner and anonymous-sign-in JWTs, input limits, hashtag de-duplication, atomicity, idempotency per sender, the
  length CHECKs (raw content 4000 accepted, 4001 refused, a 1001-character Markdown content stored as is), the single `send_kudos` overload and the `kudos_feed` masking of an anonymous kudos. `kudos_recipient_options.test.sql` (16) checks the view's exact
  columns, grants, that the caller is left out, and `[]` for an account matching no sunner. `kudos_image_upload_policy.test.sql` (65) checks
  the Storage INSERT policy (own kudos only, name pattern, no UPDATE/DELETE), `is_kudos_sender`, `record_kudos_images` and the
  function grants.
