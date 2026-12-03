package com.thanhdnv.saa.e2e

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.e2e.support.E2EConfig
import com.thanhdnv.saa.e2e.support.SaaAppDriver
import com.thanhdnv.saa.e2e.support.holdsFor
import com.thanhdnv.saa.ui.shell.DialogSystemInput
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * J2 (AC 7, 8): the server revokes the session while the app is in the background. The next foreground asks the
 * server (the token itself is still far from expiry, so only that round trip can tell) and shows the single-OK
 * dialog over the tab the user was on (Profile), which stays underneath with the same account. Only OK closes it; a
 * kill brings it back over a fresh Home.
 *
 * Steps run one per `am instrument` (cold start each); the script force-stops the app between them.
 */
@E2E
@RunWith(AndroidJUnit4::class)
class RevokedSessionJourney {
    @get:Rule
    val app = SaaAppDriver()

    private val screens get() = app.screens
    private val account = E2EConfig.googleAccount

    @Test
    @E2EJourneyStep
    fun step1_revokedInTheBackground_foregroundShowsTheDialogOverProfile() {
        app.launchSignedOut()
        app.signIn(account)
        app.openProfile(account)
        app.background()
        app.goTrue.revokeStoredSession()
        app.foreground()

        assertTrue("no dialog in 20 s", screens.awaitExpiredDialog())
        // Q1: the card may cover Profile's centred content; Profile with the right account must still be underneath.
        assertTrue("email outside dialog missing", screens.isProfileEmailInActivityRoot(account))
        assertTrue("Logout outside dialog missing", screens.isProfileLogoutInActivityRoot())

        DialogSystemInput.pressBack()
        assertTrue("dialog gone after Back", holdsDialog())
        DialogSystemInput.tapOutsideBelow(screens.text(R.string.session_expired_ok))
        assertTrue("dialog gone after outside tap", holdsDialog())
        app.handOverSession() // the host force-stops the app with the dialog up
    }

    @Test
    @E2EJourneyStep
    fun step2_afterAKill_theDialogComesBack_andOkEndsOnLogin() {
        app.launch()
        if (!screens.awaitHome()) {
            fail(if (screens.isLoginShown()) "Login, not Home+dialog" else "Home not shown after relaunch")
        }
        assertTrue("no dialog after relaunch", screens.awaitExpiredDialog())

        screens.tapExpiredOk()
        assertTrue("still Home", screens.awaitLogin())
        assertFalse("stored session not cleared after OK", app.goTrue.hasStoredSession())

        app.pressBack()
        assertTrue("Back on Login did not leave the app", app.awaitLeft())
    }

    /** Dismissal would be asynchronous (OK clears the session first), so "still open" must hold for a window. */
    private fun holdsDialog(): Boolean = holdsFor(E2EConfig.ABSENCE_WINDOW_MS) { screens.isExpiredDialogShown() }
}
