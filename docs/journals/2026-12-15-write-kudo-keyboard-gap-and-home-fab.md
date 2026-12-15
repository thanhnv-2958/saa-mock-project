# Write Kudo keyboard gap (~102dp) and the Home FAB rewire

**Date**: 2026-12-15 10:49
**Severity**: high
**Component**: Android shell (`SignedInShellRoute.kt`, `SignedInShellTabBody.kt`), Write Kudo (`WriteKudoScreen`), local Supabase seed (`seed_write_kudo.sql`), pgTAP suite
**Status**: resolved

## What Happened

Commit `19044ae` fixed a visible gap on Write Kudo: about 102dp of empty space sat between the keyboard and the input fields. The same commit made the Home FAB pen open Write Kudo instead of the coming-soon dialog. Commit `29c40bd` seeded fake sunners so the recipient list is not empty during local testing. Commit `9ecfcef` updated the docs.

## The Brutal Truth

The gap was a shell bug, not a screen bug: the shell padding and the screen's `imePadding()` stacked on the same inset. The screen was where the symptom showed, so that is where the eye goes first.

The recipient list being empty on the device was a data problem that looked like an app problem. A real Google account is not in `sunners`, so `recipient options` and `send_kudos` return nothing for it. Anyone testing by hand on a fresh DB will hit this.

## Technical Details

- Gap measured by the regression test on device: **101.87dp RED → 0.0dp GREEN**.
- Root cause: `SignedInShellRoute.kt` applied the Scaffold content padding from the bottom-bar slot without `consumeWindowInsets(padding)`. `WriteKudoScreen` then called `imePadding()`, which added the full IME height on top of the bottom-bar padding.
- Fix: `.padding(padding).consumeWindowInsets(padding)`.
- Reviewer noted the old `FabPen -> onComingSoon` branch at `SignedInShellTabBody.kt:88` is now dead code (deferred cleanup). The `writeKudoFromHome` flag is recomputed on re-entrant open; unreachable today.
- pgTAP: 5 failures on a DB dirtied by manual device testing (extra hearts, a real account in `sunners`). After `supabase db reset`: **514/514 PASS**.
- Evidence gate blocked once: the reviewer's `acceptanceCovered` did not repeat criteria text word for word.

## What We Tried

1. Reading the shell's Scaffold padding. That exposed the missing `consumeWindowInsets`. This is the fix that went in and measured 0.0dp.
2. Seeding fake sunners with `seed_write_kudo.sql` for the empty recipient list, plus a local-only snippet linking signed-in accounts to `sunners`. The link snippet stays out of migrations.

The log does not record any other approach to the gap. Earlier dead ends, if any, were not written down.

## Root Cause Analysis

Under edge-to-edge, a padding derived from insets must be consumed before any child reads the same insets. Otherwise the child counts the space twice. The shell owned the padding and the screen owned the IME, and nothing wired them together. The test suite had no assertion on the gap, which is why it passed until someone looked at the device.

## Lessons Learned

- Any `padding(...)` derived from `WindowInsets` in a parent needs `consumeWindowInsets(...)` before children use `imePadding()` or `navigationBarsPadding()`.
- Measure layout gaps on the device in a test, not by eye. The 102dp number is what made the fix provable.
- pgTAP counts assume a freshly reset DB. Run `supabase db reset` before the suite, and keep manual testing off the DB under test.
- Repeat acceptance criteria verbatim in evidence, or the gate will refuse them.

## Next Steps

- Remove the dead `FabPen -> onComingSoon` branch in `SignedInShellTabBody.kt:88`. Owner: unassigned. Before the next Home FAB change.
- Make the `writeKudoFromHome` flag idempotent on re-entrant open, even though it is unreachable today. Owner: unassigned. Low priority.
- Document in the local setup notes that real accounts need a `sunners` link before Write Kudo lists recipients. Owner: unassigned. Before the next device session.
