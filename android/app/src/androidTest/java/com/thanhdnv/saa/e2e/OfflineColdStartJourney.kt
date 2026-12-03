package com.thanhdnv.saa.e2e

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.e2e.support.E2EConfig
import com.thanhdnv.saa.e2e.support.SaaAppDriver
import com.thanhdnv.saa.e2e.support.holdsFor
import com.thanhdnv.saa.e2e.support.pollUntil
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * J1 (AC 6, 7): a stored session opens Home offline, and being offline is never read as a rejection; once back
 * online, the next start learns from the server that the session was revoked meanwhile.
 *
 * Host actions between steps: before step 2 airplane mode on AND `adb reverse --remove tcp:54321` (the reverse runs
 * over USB, so airplane mode alone still reaches the local server); before step 3 both undone.
 */
@E2E
@RunWith(AndroidJUnit4::class)
class OfflineColdStartJourney {
    @get:Rule
    val app = SaaAppDriver()

    private val screens get() = app.screens
    private val account = E2EConfig.googleAccount

    @Test
    @E2EJourneyStep
    fun step1_signIn_thenTheServerRevokesTheSession() {
        app.launchSignedOut()
        app.signIn(account)
        app.goTrue.revokeStoredSession() // the app is not told: no foreground follows in this process
        app.handOverSession()
    }

    @Test
    @E2EJourneyStep
    fun step2_offlineColdStart_opensHome_andShowsNoDialog() {
        assertFalse("precondition: the device is still online", app.isOnline())
        assertNull("precondition: the local server is still reachable", app.goTrue.healthOrNull())

        app.launch()
        assertTrue("Home not shown offline", screens.awaitHome())
        // No offline cache: Home can only say it failed to load. The session dialog must not appear for it.
        assertTrue("load-error popup not shown offline", screens.awaitLoadErrorShown())
        assertTrue("session dialog shown offline", holdsFor(E2EConfig.ABSENCE_WINDOW_MS) { !screens.isExpiredDialogShown() })
        app.handOverSession()
    }

    @Test
    @E2EJourneyStep
    fun step3_onlineColdStart_showsTheDialog_andOkEndsOnLogin() {
        assertTrue(
            "precondition: the device or the local server is not back",
            pollUntil(E2EConfig.NETWORK_TIMEOUT_MS) { app.isOnline() && app.goTrue.healthOrNull() == 200 },
        )

        app.launch()
        assertTrue("Home not shown", screens.awaitHome())
        assertTrue("no dialog in 20 s", screens.awaitExpiredDialog())
        screens.tapExpiredOk()
        assertTrue("still Home after OK", screens.awaitLogin())
        assertFalse("stored session not cleared after OK", app.goTrue.hasStoredSession())
    }
}
