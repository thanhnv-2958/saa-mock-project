# Kudos tab: Popup filter menu lost its scroll-to-selected, Highlight fades drawn inside the pager, and RED evidence that was weaker than it looked

**Date**: 2026-12-10 20:02
**Severity**: medium
**Component**: Android Kudos tab (`KudosFilterMenu.kt`, `KudosFilterMenuPositioning.kt`, Highlight carousel), pgTAP and JVM RED backfill, on-device E2E (Samsung A22)
**Status**: ongoing

## What Happened

Plan `261209-1000-kudos-screen` went from spec to delivery in two days: 11 phases, 9 commits on `feat/home-kudos` (`afd2dc2..33ca64b`), pushed. The PR is not open yet because the active `gh` account is read-only; the user has to switch accounts or use the compare URL.

Three fixes landed after the phases were marked done, all from visual review against MoMorph: the Highlight side fades (`7504060`), the Rising and Legend Hero title chips (same commit), and the G4 hashtag filter menu (`e2472a5`, `33ca64b`). Separately, the RED evidence for phases 02-10 was backfilled after the fact so the TDD record would not be missing.

## The Brutal Truth

The filter menu should not have been a Material `DropdownMenu` in the first place. It was accepted in phase 01 and only re-checked at G4, late. That is the cost of "visual-contract" work: nothing in the test suite noticed the menu opening in the wrong place.

The scroll-to-selected fix was a no-op on the first try, and I only found out by running it on the device. The code looked right. It was not.

The RED backfill is the part I trust least. Some pgTAP "REDs" are aborts on missing relations, and some checks pass vacuously when the object is absent. The record says RED, but for those checks it is weaker than an assertion failure.

## Technical Details

- **Highlight fade**: the fade was drawn inside the pager width instead of from the screen edge. Fix: `SideFade` takes `sidePadding`, width `min(79dp, sidePadding)`, full pager height via `matchParentSize`, gradient via `drawBehind`.
- **Filter menu**: `DropdownMenu` replaced by `Popup` with a custom `PositionProvider`: 4dp below the 40dp field, max height 252dp with `verticalScroll`, 40dp rows.
- **Scroll-to-selected no-op**: `LaunchedEffect` ran outside the Popup's composition. Fix: run it inside, `withFrameNanos {}` before `bringIntoView`.
- **E2E runner**: `am instrument` exits 0 even on failure. Parse the `OK` / `FAILURES` line, not the exit code. Precondition abort is exit 2 and is kept out of the evidence.
- **Env failure, not counted**: GoTrue could not resolve googleapis (Docker DNS), so the `id_token` grant returned 400.
- **RED backfill**: pgTAP RED exit 1 then restored to 317 PASS. JVM 417/417 and instrumented 88/88 restored after 22 owner classes went RED on assertions.

## What We Tried

- Scroll-to-selected in the Popup, first attempt: no-op. Moved the effect into the Popup composition and waited a frame. Works.
- One Gradle run failed on a cache lock held by another daemon. Use `run-gradle-with-lock.sh`.
- Home sign-in E2E failure: traced to a pre-existing Credential Manager flake (no GoTrue `/token` request in the log). Logged in `evidence/e2e-flake-log.json`.

## Root Cause Analysis

Layout bugs hide in the seams between a parent and a child layout pass. The fade was measured against the pager, not the screen. The Popup runs its own composition, so an effect in the parent never reached it. Both were invisible to unit tests and only showed up against the design.

The doc citations also rotted. The menu code moved into `KudosFilterMenu.kt` and `KudosFilterMenuPositioning.kt`, and every line-number reference in the spec had to be re-pointed by hand.

## Lessons Learned

- Give the Popup/Dialog its own check. Its content is not covered by the parent's `LaunchedEffect`.
- Cite symbols, not line numbers, in specs. Line numbers rot on the first refactor.
- Backfilled RED is evidence only if it fails on assertions. A pgTAP check that aborts on a missing relation proves nothing about the behaviour.
- Parse the instrumentation output, not the exit code.

## Next Steps

- Open the PR (whoever holds a write-capable `gh` account, or use the compare URL).
- Open items, 8 todo lines: 04 authenticated `curl`; 05 AppContainer and files under 200 lines; 07 Home/Awards untouched check; 08 scroll holder/TabBody; 10 live smoke and visual verdict (x2); 11 baseline run and two consecutive full green runs (x2). Owner: implementer/tester, before merge.
- Human sign-off on the backend (given 2026-12-10) and the deploy checklist (W3/W4, seed) before anything reaches a non-local environment.

**Status:** ongoing
