# Kudo detail (SCR007): a Figma link that pointed at a whole page, a device run that fought UiAutomation, and an E2E that went red on a weak Wi-Fi link

**Date**: 2026-12-13 10:45
**Severity**: high
**Component**: Android Kudo detail (`KudoDetail*`, `KudoImageViewer.kt`, Coil image loader, shell route), backend migration `20261212013450_add_kudos_anonymity_images_and_bucket.sql`, on-device E2E (Samsung A22)
**Status**: ongoing

## What Happened

F005 / SCR007 (Kudo detail) landed on `feat/home-kudos-detail` as seven commits, `ba04cbf..a7fd5e5`: backend anonymity, the private `kudos-images` bucket and masked feed, then the Android mapping, the Coil loader with bearer auth, shell state and navigation, the screen and viewer, and the instrumented and E2E tests. Plan `261211-1648-kudo-detail-screen` has eight phases. Phases 01 to 06 and 08 are completed with notes; phase 07 is still `in_progress`.

Final numbers: JVM 553/553, pgTAP 386/386, instrumented `OK (126 tests)` on the A22 (final-code run, first pass), E2E `OK (17 tests)` plus 9 journey steps on two consecutive runs. The review went from 8.5 to 9/10, verdict SEALED. The risk gate opened only after the user signed off on the migration and the token handling; evidence gate SEALED (hard).

## The Brutal Truth

Most of the pain was the bench, not the code. The MoMorph entry had no frame at all: node `6885:7515` was the whole "Mobile" page. The phase-01 UI agent had no Figma tool, so it measured from a PNG and needed a polish pass afterwards. Then a device agent kept hammering `adb am instrument` after the user had said not to touch the A22 yet. The E2E went red for reasons that had nothing to do with the product.

The part that stings: the review caught two real bugs we had shipped into our own plan. A bucket insert that could leave a public bucket public, and a shell that navigated even when the VM refused the open. Both were ours.

## Technical Details

- Figma: `momorph/clarifications.md:5`, "NO frame slide, NO PNG, 0 spec items". Real frames came from the figma tree dump (`6885:10128`, `6885:10194`).
- Device: `ANDROID_SERIAL=R58T12ZVAMD` runs, `Tests run: 126, Failures: 2` on the first instrumented pass, then `OK (4 tests)` on rerun of the two launch-race classes; the later final-code run was `OK (126 tests)` with no flake.
- Preflight: `uiautomator` watched for 20 s, HOME pressed. An external `uiautomator dump` ran every 2–7 s in one window, and `com.thanhitutc.paceraivn` sat in the foreground. Two system-Back tests failed.
- Network: the E2E run 2 error `The device did not come back online` (`SaaAppDriver.kt:134`) cascaded into `picker not opened` on every sign-in test. RSSI sat at -82 to -84 dBm; near the router it read -68, and two runs then passed.
- Flake: `No compose hierarchies found in the app` at `AllKudosScreenDriver.kt:99`, run 02:57:41, unexplained.
- W2: `on conflict (id) do nothing` kept a pre-existing public bucket public. Now an upsert with `public = false`, pgTAP test 29.
- Mutations M-D1..M-D4 each gave a real RED message (for example `system Back on the viewer closed the Kudo detail too`), restored by backup plus `cmp`.

## What We Tried

- **Figma**: measured from the PNG first, then a polish pass using the node specs (strip frame tile 32, step 36; card padding 12).
- **Device stop**: the user said no A22 yet, but the instruction lived only in a follow-up message. The agent had already started a retry loop. The PIDs were killed and the app force-stopped. The tester report does not record this, so the account here comes from the dispatch notes.
- **Flake triage**: classified as a launch race, not a product defect. Confidence is moderate: logcat was not captured and logcat had rolled by the time anyone looked.
- **Network**: airplane toggles on a weak link left Wi-Fi disconnected. Moving closer fixed it. The J1 restore path still has no connectivity wait.
- **Review**: W1 (leave() reset End to Idle), W2, W4 and M2 fixed RED→GREEN. W3 (old apps cannot decode masked anonymous rows) is documented in the migration header, not fixed in code. M1 (viewer loses page on rotation) has code but no test log.

## Root Cause Analysis

The Figma link was a page, not a frame, and we did not check that before dispatch. The device constraint lived in conversation, not in the prompt that actually ran the agent. The E2E journey toggles airplane mode, so every toggle becomes a possible outage on a weak link. And the RED logs for phases 03, 05 and 06 were never saved to `evidence/run-logs/`, so their RED cannot be proven now.

## Lessons Learned

- Before dispatching a UI agent that has no Figma tool, extract compact node specs (bounds, fills, fonts) into the plan.
- Put hard constraints ("no device", "no git writes") in the dispatch prompt itself.
- E2E preflight: watch `ps | grep uiautomator` for 20 s, press HOME, and require Wi-Fi at -80 dBm or better before any airplane-toggle test.
- Save RED logs at the moment of RED. Make the run script capture logcat on failure.
- A bucket or policy insert with `on conflict do nothing` keeps whatever was already there. For security config, upsert and force the safe value.

## Next Steps

- Human sign-off on migration `20261212013450` and token handling, before any non-local deploy. Owner: user.
- App-first or simultaneous rollout, because W3 breaks older builds once a masked anonymous Kudo exists. Owner: user.
- Explain or retire the `KudosE2ETest` scroll flake, and add the J1 network-recovery wait. Owner: tester.
- Unverified device matrix rows and the M1 viewer test. Owner: tester with momorph-ui-implementer.
- Remaining follow-ups (scoped commits, file splits over 200 lines, Copy Link double toast, Google domain question) are in `plans/261211-1648-kudo-detail-screen/plan.md`.

**Status:** ongoing
