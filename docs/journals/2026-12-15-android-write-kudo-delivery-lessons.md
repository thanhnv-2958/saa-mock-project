# Write Kudo (F007): a Back the keyboard ate first, a device that dozed through a run, and an upload that could hold the screen for ten minutes

**Date**: 2026-12-15 09:00
**Severity**: high
**Component**: Android Write Kudo (`kudos/write/*`, `ui/kudos/write/*`, `ui/shell/ShellKudosNavigation.kt`), backend migration `20261214015313_add_send_kudos_and_kudos_image_upload.sql`, on-device E2E (Samsung A22)
**Status**: ongoing

## What Happened

F007_KudosCompose (SCR008 Write Kudo, SCR009 Community Standards) landed on `feat/home-write-kudo` as four commits: `db6bf37` backend (`send_kudos`, `record_kudos_images`, `is_kudos_sender`, recipient view, storage policy), `0b1344e` Android feature, `6caa06b` tests, `415ce10` specs and docs. Final seal on the final tree: pgTAP 514/514, JVM 659/659, lint 0 errors, instrumented 153 OK, full on-device E2E green on the A22, database back at 388 kudos and 6 objects. Reviewer went from 8.5 to 9/10, SEALED for the local-Supabase scope. The hard evidence gate stayed closed until the user signed off the migration and token handling on 2026-12-14.

## The Brutal Truth

The Back bug cost an afternoon because the first explanation was wrong. We blamed stale ViewModel state. It was the IME: the keyboard consumes the first Back press, the recipient dropdown stayed open, and the next Back is what left the screen. Anyone who has shipped a Compose text field knows the keyboard takes Back first.

The galling part is the upload lock. Phase `UploadingImages` ignores Back and every tab, by spec (FR-421). Images upload one by one at supabase-kt's default 120 s transfer timeout. A stalled link meant up to 10 minutes of a frozen screen, after the Kudos was already saved. Our fake repository never stalls, so no test could see it. The reviewer found it on paper.

The device runs were the other drain. Run 1 of the non-E2E suite went red because the phone was Dozing, not because the app was broken. Later a USB reset killed a green-looking run. Both were environmental and both still cost a rerun and a long look at our own code.

## Technical Details

- Back fix: the recipient dropdown closes when the keyboard hides (pre-draw listener, `WriteKudoRoute.kt:117-127`). `clearFocus()` and keyboard hide run before send and before the options-load-failed toast (`WriteKudoRoute.kt:156-161`).
- Upload bound: image phase wrapped in `withTimeoutOrNull(60 s)` with `?: imageUris.size` (`WriteKudoSender.kt:63-67`). Pinned by `WriteKudoViewModelUploadTimeoutTest`.
- Residual: the timeout can cancel `record_kudos_images` mid-flight, so the server may commit while the UI says failed. Not run against a real stalled network.
- Dozing: `java.lang.IllegalStateException: No compose hierarchies found in the app ... setContent was not called`, eight failures, run cut at test 25, `am instrument` exit 255 (`phase-09-temper-instrumented-run1-dozing.log`).
- USB: `UsbFfs: connection terminated` followed 24 ms later by `UiAutomation service owner died`. Same tree, rerun green.
- Lint: 0 errors. Warning count is unreconciled: 30 in the temper run, 19 legacy in the seal.
- Mutations M-W1..M-W4 each failed on the intended assertion. Each file restored and proven by sha256.

## What We Tried

- Keyboard Back: stale-state hypothesis refuted by the logs. Fixed in the view layer, not the ViewModel.
- Upload bound: chose a phase-level timeout over shrinking `transferTimeout`, so a slow but progressing file is not cut short.
- Device verdict: `am instrument` exit codes are not trustworthy here: 0 on runs that printed `FAILURES!!!` (`phase-09-review-fix-android-w3-red.log`, three RED runs, `am-exit=0`), 255 on the cut run. Verdict now comes from the `OK (` or `FAILURES` line.
- `hideKeyboard` flake in the E2E driver: re-issue loop, 5 green runs.
- JVM rerun reported "1 from cache", which proved nothing. Reran with `--no-build-cache`.
- The `build/` read hook blocked lint XML. Used a scratchpad Gradle init script that writes a text report. Did not route around the hook.
- A `git-manager` subagent wrote a different `Co-Authored-By` trailer than the brief. Fixed by rewording the unpushed commits.

## Root Cause Analysis

We modelled focus and popup state in the ViewModel and forgot the IME is its own window with its own Back dispatch. We wrote a "cannot leave while uploading" state with no time bound, and inherited the supabase-kt 120 s default without checking it. The device runner did not check screen state before starting, so a Dozing phone looked like a broken app. And we trusted a delegated commit's trailer without reading it.

## Lessons Learned

- A new "cannot leave" state ships with its timeout in the same change.
- Before any instrumented run: `dumpsys power | grep mWakefulness`, and classify USB or transport failures before opening app code. This recurred in part from the device preflight lesson in 2026-12-13.
- Parse verdicts, not exit codes. Keep the `-e notClass` filter so the `@E2E` class stays out of the one-process run.
- Save RED evidence at the moment of RED. The mutation log did this and it held up under review; keep doing it.
- Check trailers on delegated commits before anything is pushed.

## Next Steps

- Before any non-local deploy: write the auth pre-deploy checklist (email provider off, anonymous sign-ins off, Google only) and keep the R8 real-send gate from `docs/system/permissions.md`. Owner: user.
- Real-network stall test for the upload bound and the timeout-versus-record race. Owner: tester.
- Remove the DIAG `Log.i` lines from `WriteKudoScreenDriver.kt` (reviewer S7). Owner: tester.
- Decide the lint warnings: accept them or fix them. Owner: user.
- Open: on-screen capture of the nickname error (finding 13), still unverified.
- Deferred: bucket `file_size_limit` (S1), split of `run-e2e-on-device.sh` at 335 lines (S6), IME-aware toast host, Samsung photo picker, EN/JA native review.

**Status:** ongoing
