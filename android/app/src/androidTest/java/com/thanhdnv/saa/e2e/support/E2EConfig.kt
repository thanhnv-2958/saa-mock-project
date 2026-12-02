package com.thanhdnv.saa.e2e.support

import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.time.Duration.Companion.minutes

/** Runner arguments and timing rules shared by every E2E test. */
object E2EConfig {
    private const val ACCOUNT_ARG = "googleAccount"

    /**
     * The Google account already signed in on the device. Arrives only as a runner argument and is never printed:
     * failure messages say `<account>`. Missing means the run FAILS; an E2E test never skips silently.
     */
    val googleAccount: String
        get() = InstrumentationRegistry.getArguments().getString(ACCOUNT_ARG)?.trim()?.takeIf { it.isNotEmpty() }
            ?: throw AssertionError("Runner argument '$ACCOUNT_ARG' is missing: run scripts/e2e/run-e2e-on-device.sh")

    const val PICKER_TIMEOUT_MS = 20_000L
    const val HOME_AFTER_ACCOUNT_TAP_TIMEOUT_MS = 30_000L

    /** Foreground validation waits up to 10 s for the SDK to settle, then one server round trip. */
    const val DIALOG_AFTER_FOREGROUND_TIMEOUT_MS = 20_000L

    /** Any other screen change: launch, Login after logout or OK, the app leaving after Back. */
    const val SCREEN_TIMEOUT_MS = 20_000L

    /** Wi-Fi coming back after airplane mode, or going away after it. */
    const val NETWORK_TIMEOUT_MS = 30_000L

    /** How long something must stay absent before "it did not happen" is believed. */
    const val ABSENCE_WINDOW_MS = 12_000L

    /** E3: the picker must not open while offline. */
    const val PICKER_ABSENCE_WINDOW_MS = 3_000L

    const val POLL_INTERVAL_MS = 250L

    /** A token revoked for a test must be this far from expiry, so only a server round trip can reject it. */
    val MIN_TOKEN_LIFETIME = 5.minutes
}

/** Observes [condition] every 250 ms until it holds or [timeoutMs] passes. Observation only: nothing is retried. */
fun pollUntil(timeoutMs: Long, condition: () -> Boolean): Boolean {
    val deadline = SystemClock.uptimeMillis() + timeoutMs
    while (true) {
        if (condition()) return true
        if (SystemClock.uptimeMillis() >= deadline) return false
        SystemClock.sleep(E2EConfig.POLL_INTERVAL_MS)
    }
}

/** True when [condition] holds at every check for the whole [windowMs]: an absence window. */
fun holdsFor(windowMs: Long, condition: () -> Boolean): Boolean = !pollUntil(windowMs) { !condition() }
