package com.thanhdnv.saa.e2e

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.e2e.support.E2EConfig
import com.thanhdnv.saa.e2e.support.SaaAppDriver
import com.thanhdnv.saa.e2e.support.pollUntil
import com.thanhdnv.saa.language.AppLanguage
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * J3 (AC 9): a language picked on Login survives a cold start and drives Home, both dialogs and Login again.
 * The language the app had before is saved in step 1 and restored at the end of step 2.
 */
@E2E
@RunWith(AndroidJUnit4::class)
class LanguageJourney {
    @get:Rule
    val app = SaaAppDriver()

    private val screens get() = app.screens
    private val account = E2EConfig.googleAccount
    private val en = AppLanguage.EN

    @Test
    @E2EJourneyStep
    fun step1_englishPickedOnLogin_thenSignIn_homeIsEnglish() {
        val before = app.storedLanguage()
        assertNotEquals("precondition: the app language must not start as EN", en, before)
        savedLanguageFile().writeText(before.name)

        app.launch()
        assertTrue("Login copy not ${before.code}", screens.awaitLogin(before))
        screens.selectLanguage(en)
        assertTrue("Login copy not EN", screens.awaitLogin(en))
        app.signIn(account)
        app.handOverSession()
    }

    @Test
    @E2EJourneyStep
    fun step2_coldStart_keepsEnglish_inHomeBothDialogsAndLogin() {
        try {
            app.launch()
            if (!screens.awaitHome(en)) {
                fail(if (screens.isHomeShown(AppLanguage.VN)) "Home in VN" else "Home not shown in EN")
            }

            app.openProfile(account)
            screens.tapLogout(en)
            assertTrue("logout dialog not EN", screens.awaitLogoutConfirm(en))
            screens.tapLogoutCancel(en)
            assertTrue("logout dialog still open", pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { !screens.isLogoutConfirmShown(en) })
            assertTrue("Profile not shown after Cancel", screens.isProfileShown(account, en))

            app.background()
            app.goTrue.revokeStoredSession()
            app.foreground()
            assertTrue("expired dialog not EN", screens.awaitExpiredDialog(en))
            screens.tapExpiredOk(en)
            assertTrue("Login after OK not EN", screens.awaitLogin(en))
        } finally {
            restoreSavedLanguage()
        }
    }

    private fun restoreSavedLanguage() {
        val file = savedLanguageFile()
        val saved = file.takeIf { it.exists() }?.readText()?.let(AppLanguage::valueOf) ?: return
        runBlocking { app.saveLanguage(saved) }
        file.delete()
    }

    private fun savedLanguageFile() = File(app.journeyFilesDir, "e2e-saved-app-language")
}
