package com.thanhdnv.saa.e2e

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.e2e.support.E2EConfig
import com.thanhdnv.saa.e2e.support.SaaAppDriver
import com.thanhdnv.saa.e2e.support.holdsFor
import com.thanhdnv.saa.e2e.support.pollUntil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** E1-E3: "LOGIN With Google" against the real picker, the real Google account and the local Supabase. */
@E2E
@RunWith(AndroidJUnit4::class)
class SignInE2ETest {
    @get:Rule
    val app = SaaAppDriver()

    private val screens get() = app.screens
    private val account = E2EConfig.googleAccount

    /**
     * E1 (AC 2, 3, 5): any Google account signs in to Home. While the picker is up the sign-in is in flight: the spinner
     * shows in the button and another LOGIN click changes nothing (BR-003). That Login is read under the picker. The
     * account's email is on the Profile tab, not Home.
     */
    @Test
    fun deviceAccount_signsIn_toHome_withASessionTheServerAccepts() {
        app.launchSignedOut()
        screens.tapLogin()
        assertTrue("picker not opened", app.picker.awaitOpen())

        val covered = app.coveredLogin
        assertTrue("spinner missing", covered.isSpinnerShown())
        covered.clickLogin()
        assertTrue(
            "second LOGIN click changed the state (spinner gone, picker closed or an error line shown)",
            holdsFor(E2EConfig.ABSENCE_WINDOW_MS) {
                covered.isSpinnerShown() && app.picker.isOpen() && !covered.isAnyErrorLineShown()
            },
        )

        app.picker.chooseAccount(account)
        assertTrue("Home not shown after sign-in", app.awaitHomeAfterAccountTap())
        app.openProfile(account)
        val session = checkNotNull(app.goTrue.storedSession()) { "No session stored after sign-in" }
        val user = app.goTrue.getUser(session.accessToken)
        assertEquals("GET /user with the stored token answered $user", 200, user.status)
    }

    /** E2 (AC 4): Back on the picker is a cancel: idle Login, no error line, no spinner. */
    @Test
    fun backOnThePicker_returnsToIdleLogin_withoutAnErrorLine() {
        app.launchSignedOut()
        screens.tapLogin()
        assertTrue("picker not opened", app.picker.awaitOpen())

        app.picker.cancel()
        assertTrue("picker still open after Back", app.picker.awaitClosed())
        assertTrue("spinner still shown after the cancel", pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { !screens.isSpinnerShown() })
        assertFalse("generic line shown", screens.isGenericErrorShown())
        assertFalse("network line shown", screens.isNetworkErrorShown())
        assertTrue("not on Login after the cancel", screens.isLoginShown())
    }

    /** E3 (AC 4): offline, LOGIN shows the network line at once and never opens the picker. */
    @Test
    fun offline_loginShowsTheNetworkLine_andNeverOpensThePicker() {
        app.launchSignedOut()
        app.enableAirplaneMode()
        try {
            assertTrue("still online in airplane mode", pollUntil(E2EConfig.NETWORK_TIMEOUT_MS) { !app.isOnline() })
            screens.tapLogin()
            assertTrue("picker opened", holdsFor(E2EConfig.PICKER_ABSENCE_WINDOW_MS) { !app.picker.isOpen() })
            assertTrue("network line not shown", pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { screens.isNetworkErrorShown() })
        } finally {
            app.restoreNetwork()
        }
    }
}
