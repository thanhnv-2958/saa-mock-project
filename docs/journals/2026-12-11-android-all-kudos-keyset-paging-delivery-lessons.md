# All Kudos (SCR006): deep pages would have run like OFFSET, duplicate load-more was our HTTP client's retry, and a review finding that had no trigger

**Date**: 2026-12-11 15:43
**Severity**: medium
**Component**: Android All Kudos screen (`SupabaseKudosRepository.kt`, `KudosViewModel.kt`, `AllKudosLoaders.kt`), backend `kudos_created_at_id_idx`, pgTAP keyset test, on-device E2E script
**Status**: resolved

## What Happened

Plan `261210-2113-view-all-kudos-screen` shipped the All Kudos screen as four commits on `feat/home-view-all-kudos`: `3946d16` (backend index on `kudos(created_at desc, id)`), `185afa4` (Android feature with keyset infinite scroll), `65b6b74` (E2E script fix), `dda76be` (SCR006 spec, screen list, changelog, architecture docs). All seven phases are done; the final post-review run on the final code was green (pgTAP 328, JVM 475, instrumented 105, E2E 15).

## The Brutal Truth

The reviewer caught the paging bug, not us. The query looked right, the page-1 plan looked right, and the test we wrote only checked page 1. On a cursor page the planner would have quietly fallen back to scanning. Nothing in CI would have shown it until the table grew.

The duplicate load-more requests in debugging cost a day of chasing ghosts. They were our HTTP client retrying, not our code.

## Technical Details

- Cursor page: `or(lt("created_at", c), and(eq("created_at", c), gt("id", id)))`. The index was used only as a `Filter`, not an `Index Cond`, so deep pages cost like OFFSET.
- Fix: redundant bound `lte("created_at", createdAt)` (`SupabaseKudosRepository.kt:45`). pgTAP `kudos_feed_keyset_index.test.sql:38-49` now asserts `Scan using kudos_created_at_id_idx on kudos ... Index Cond: (created_at <= ` for a cursor page.
- Duplicates: `postgrest-kt 3.9.0` `RestRequestExecutor` retries GET up to `maxRetries` 3, backoff 1/2/4 s, header `x-retry-count`. Proxy run showed four requests with the same cursor, gaps 1.18/2.18/4.18 s. App installs `Postgrest` with no config. The user kept defaults.
- Stale-toast race the reviewer described: the shell reset never fires on `SignedIn` to `Rejected`. The real gap was a 401 from another screen while an All Kudos page was in flight. Fix: `KudosViewModel.kt:66` calls `allKudosLoaders.leave()` on `Rejected`.
- E2E: script wrote into the app `files/` dir before it existed after `pm clear`. Fixed with `mkdir -p` in `run-e2e-on-device.sh` (`65b6b74`).
- Tooling: a hook blocks reading `build/`, so test totals came from a Gradle init-script. `connectedDebugAndroidTest` uninstalls the app and test APK afterwards, wiping data.

## What We Tried

- Keep the `or` cursor and trust the index. Rejected after the reviewer's `EXPLAIN` showed Filter.
- Add a redundant `lte` bound. Kept. The plan now shows an Index Cond.
- Add another load-more guard for the duplicates. Rejected. The existing CAS guard in `loadMore()` held; the debugger found no double fire.
- Change global `maxRetries`. Not done. Per-request `noRetry()` on All Kudos reads is the option if slow failure bites.
- Phase 04 used mutation-proven E2E evidence (M-A1..A4) instead of a pre-code RED. Accepted by the user.

## Root Cause Analysis

The spec tested the first page because that is the page people see. Keyset paging is only fast when the cursor predicate itself is index-bounded, and the planner only proves that on the second page. The duplicate-request scare came from assuming the app issued the request, without checking the HTTP client's retry policy. The stale-toast finding came from a review written from the code's shape, not from the lifecycle that triggers it.

## Lessons Learned

- Plan-test the cursor query, not page 1. Assert `Index Cond`, not just that the index exists.
- Before chasing duplicate-request bugs, check the HTTP client's retry and timeout config.
- Verify a review finding's trigger before fixing it as written.
- Appending a `## SCR006` section to `docs/generated/screen-list.md` changes the section-body sha of SCR005. Refresh both in `docs/.rebuild-state.json`.
- Gradle `connectedDebugAndroidTest` wipes app data; reinstall before any `am instrument` run.

## Next Steps

- Human sign-off on migration `20261211091500` before any non-local deploy. Owner: user.
- Decide on per-request `noRetry()` for All Kudos reads. Owner: implementer, low priority.
- Open the PR once the `gh` account has write access. Owner: whoever holds it.

**Status:** resolved
