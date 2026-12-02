package com.thanhdnv.saa.e2e

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.e2e.support.E2EConfig
import com.thanhdnv.saa.e2e.support.SaaAppDriver
import com.thanhdnv.saa.e2e.support.holdsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * E4 (AC 8): logout lives on the Profile tab, asks first and ends the session on the server; Back on Home leaves the
 * app and Back on Login leaves it too.
 */
@E2E
@RunWith(AndroidJUnit4::class)
class LogoutE2ETest {
    @get:Rule
    val app = SaaAppDriver()

    private val screens get() = app.screens
    private val account = E2EConfig.googleAccount

    @Test
    fun logoutFromProfile_asksFirst_cancelKeeps_confirmEnds_andBackLeavesTheAppFromHomeAndLogin() {
        app.launchSignedOut()
        app.signIn(account)

        // Back on Home leaves the app (nothing behind it); the launcher brings back Home, still signed in.
        app.pressBack()
        val leftFromHome = app.awaitLeft()
        app.foreground()
        if (!screens.awaitHome()) {
            fail(if (screens.isLoginShown()) "Login after Back" else "Home not shown after relaunch")
        }
        assertTrue("Back on Home did not leave the app", leftFromHome)

        // Profile -> Logout -> Cancel: Profile stays and the server still accepts the session.
        app.openProfile(account)
        screens.tapLogout()
        assertTrue("logout confirmation not shown", screens.awaitLogoutConfirm())
        screens.tapLogoutCancel()
        assertTrue("Login after Cancel", holdsFor(E2EConfig.ABSENCE_WINDOW_MS) { !screens.isLoginShown() })
        assertTrue("Profile not shown after Cancel", screens.isProfileShown(account))
        val token = checkNotNull(app.goTrue.storedSession()) { "Session gone after Cancel" }.accessToken
        val afterCancel = app.goTrue.getUser(token)
        assertEquals("GET /user after Cancel answered $afterCancel", 200, afterCancel.status)

        // Logout -> confirm: Login, and the server refuses the old token.
        screens.tapLogout()
        assertTrue("logout confirmation not shown", screens.awaitLogoutConfirm())
        screens.tapLogoutConfirm()
        assertTrue("Login not shown after logout", screens.awaitLogin())
        val afterLogout = app.goTrue.getUser(token)
        assertEquals("GET /user with the old token after logout answered $afterLogout", 403, afterLogout.status)

        // Back on Login leaves the app too; the launcher brings back Login.
        app.pressBack()
        assertTrue("Back on Login did not leave the app", app.awaitLeft())
        app.foreground()
        assertTrue("Login not shown after relaunch", screens.awaitLogin())
    }
}
