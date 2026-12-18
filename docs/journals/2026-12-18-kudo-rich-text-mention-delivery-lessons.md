# Kudo rich text + @mention on Android: a compact-card crash found only on the device, and three E2E lessons

**Date**: 2026-12-18 18:26
**Severity**: high
**Component**: Android Write Kudo editor (`WriteKudoRichEditorAdapter`, `WriteKudoEditorAssist`), F005 Kudo card renderer (`KudosRichTextStyle.kt`), on-device E2E (`WriteKudoE2ETest`, `GoogleAccountPickerDriver`)
**Status**: ongoing

## What Happened

Plan `261215-1500-kudo-rich-text-mention` shipped the WYSIWYG Kudo editor (bold, italic, strike, lists, quote, link, @mention) behind one adapter, plus a formatted renderer for feed cards and detail. Four local commits on `feat/home-kudo-rich-text-mention`: `e9d7af1` (backend limit 4000), `c4f8d68` (codec and editor), `fb42524` (tests and E2E), `04e8436` (docs). Nothing is pushed yet.

The review and the on-device checks found real problems late. Those are the lessons below.

## The Brutal Truth

The worst one was a crash that every JVM test passed. A compact card in All Kudos, cut to `maxLines = 3`, threw while drawing quote bars. That takes down the whole feed, not one card. We only saw it because the tester put a quote on line 4 and looked at the device.

The E2E flakes were avoidable. Both were the same mistake: a tap on a bottom-bar button landed while the IME was still sliding up. I had already fixed this once for "Gửi đi" and did not carry the fix to "Huỷ".

## Technical Details

- Crash on device (logcat, run 1): `java.lang.IllegalArgumentException: Index 40 should be less or equal than last line's end 32` at `MultiParagraph.getLineForOffset`, called from `KudosRichTextStyle.kt` in `drawKudosQuoteBars`. The clamp used `text.length - 1`, but the laid-out text ended at offset 32.
- Fix: `kudosQuoteBarLineRanges(layout, quoteLines)` clamps to the laid-out lines. Regression: `KudosRichTextLayoutTest.kt:62`, plus `quoteBarsStayInsideACardCutToThreeLines` in the instrumented run.
- Final numbers: JVM 773/773, pgTAP 517/517, lint and `compileDebugAndroidTestKotlin` exit 0, instrumented non-E2E `BUILD SUCCESSFUL` (exit 0), full E2E passed on two clean runs after one flake.
- Reviewer: SEALED, score 9, 0 critical. Review finding D1 (a failed "@" load still took focus and raised the toast) fixed in `WriteKudoEditorAssist.kt:42-43`.
- E2E regex, before: `.*(…allow|cho phép).*` also matched "Don't allow". After: `(?is)(continue|tiếp tục|agree|đồng ý|allow|cho phép)(\s.*)?` in `GoogleAccountPickerDriver.kt:55`.

## What We Tried

- Asserting the quote bars only in JVM tests. That missed the crash. The layout tests had to be written against a `maxLines` layout, and they still needed the device to prove it.
- Expecting one Backspace after a mention pick. The test failed because a mention is an atomic token with a trailing space. The first Backspace removes the space, the second removes the mention. We kept that behaviour, and the test now presses twice (`WriteKudoE2ETest.kt:147-149`).
- Retrying the flaky runs. Run 0 failed on the tap race. The fix is `hideKeyboard()` before the bottom-bar tap (`WriteKudoE2ETest.kt:107`, `:116`).

## Root Cause Analysis

The renderer clamped quote ranges against the text length, not the laid-out lines. A `maxLines` cut makes those two differ. The JVM suite never built that layout for the bars.

The E2E flakes came from the IME. Typing opens the keyboard, the bottom bar moves, and a tap that lands on the old position misses. The same pattern had already bitten Send. The lesson was known and not applied to the other buttons.

## Lessons Learned

- Any draw path that uses `maxLines` needs a device or instrumented layout test. JVM layout does not prove what is drawn after a cut.
- In E2E, call `hideKeyboard()` before tapping any bottom-bar button in the Write Kudo screen. Do not wait for it to fix itself.
- UiAutomator `Pattern` matches the whole text. Anchor it at the start, or "Don't allow" will match "allow".
- A mention is one unit with a trailing space. Test deletion in two steps.
- Before you trust a count in a review, check it against the newest log. The reviewer's first 772 became 773 after the D1 fix.
- Ops: `connectedDebugAndroidTest` uninstalls the app at teardown. Reinstall with `installDebug`, or pass `leaveApksInstalledAfterRun=true`. The scratchpad Gradle init script that prints test totals may vanish between sessions; recreate it.

## Next Steps

- Push the four commits after the owner signs off. Owner: unassigned. Before the next device session.
- Run a release R8 smoke on device; it has never run. Owner: unassigned. Before release.
- Backlog from review: D3 (E2E does not assert the bold span), D4 (stale `contentUnreadable` after rotation), and the `WriteKudoViewModel.kt` 200-line cap, which the next change will break. Owner: unassigned.
- Device-only checks not yet observed: real Gboard timing, the "@" popup above or below the IME, TalkBack order.
