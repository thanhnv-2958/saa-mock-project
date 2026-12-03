package com.thanhdnv.saa.ui.navigation

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.shell.DialogSystemInput
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.ABOUT_AWARD
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.EMAIL
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.LOGIN_TAG
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_HOME
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The root follows the session in a real Activity window (JA texts): Login or the signed-in shell, never both. Logout
 * is on the Profile tab; Back on Profile goes to Home, and Back on Home leaves the app without ever reaching Login.
 */
@RunWith(AndroidJUnit4::class)
class AppRootSwitchTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    private val emailOnScreen = hasText(EMAIL) and !hasAnyAncestor(isDialog())

    private fun logoutButton(inDialog: Boolean) = hasText(shell.text(R.string.home_logout)) and hasClickAction() and
        (if (inDialog) hasAnyAncestor(isDialog()) else !hasAnyAncestor(isDialog()))

    private fun launch(initial: AuthSessionState) = shell.launch(initial, AppLanguage.JA)

    @Test
    fun signInShowsTheShellOnHomeAndExpiredOkReturnsToLogin() {
        launch(AuthSessionState.SignedOut)
        compose.onNodeWithTag(LOGIN_TAG).assertIsDisplayed()

        shell.auth.sessionState.value = AuthSessionState.SignedIn(EMAIL)
        shell.awaitHome()
        compose.onNode(hasText(TAB_HOME) and hasClickAction()).assertIsSelected()
        compose.onNodeWithTag(LOGIN_TAG).assertDoesNotExist()

        shell.auth.sessionState.value = AuthSessionState.Rejected(EMAIL)
        shell.waitForNode(hasText(shell.text(R.string.session_expired_message)))
        compose.onNode(hasText(ABOUT_AWARD) and !hasAnyAncestor(isDialog())).assertExists() // Home stays underneath

        compose.onNodeWithText(shell.text(R.string.session_expired_ok)).performClick()
        shell.waitForNode(hasTestTag(LOGIN_TAG))
        assertEquals(1, shell.auth.acknowledgeCalls.get())
        compose.onNodeWithText(ABOUT_AWARD).assertDoesNotExist()
    }

    @Test
    fun logoutOnProfileAsksFirstCancelStaysConfirmReturnsToLoginAndNextSignInOpensHome() {
        launch(AuthSessionState.SignedIn(EMAIL))
        val confirmMessage = hasText(shell.text(R.string.logout_confirm_message)) // in JA: resolve after launch
        shell.tapTab(TAB_PROFILE)
        shell.waitForNode(emailOnScreen)
        compose.onNodeWithContentDescription(shell.text(R.string.a11y_home_signed_in_email, EMAIL)).assertExists()

        compose.onNode(logoutButton(inDialog = false)).performClick()
        compose.onNode(confirmMessage).assertIsDisplayed()
        compose.onNodeWithText(shell.text(R.string.logout_confirm_cancel)).performClick()
        compose.onNode(confirmMessage).assertDoesNotExist()
        compose.onNode(emailOnScreen).assertIsDisplayed()
        assertEquals(0, shell.auth.signOutCalls.get())

        compose.onNode(logoutButton(inDialog = false)).performClick()
        compose.onNode(logoutButton(inDialog = true)).performClick()
        shell.waitForNode(hasTestTag(LOGIN_TAG))
        assertEquals(1, shell.auth.signOutCalls.get())

        shell.auth.sessionState.value = AuthSessionState.SignedIn(EMAIL)
        shell.awaitHome()
        compose.onNode(hasText(TAB_HOME) and hasClickAction()).assertIsSelected()
        compose.onNode(emailOnScreen).assertDoesNotExist()
    }

    @Test
    fun backOnProfileReturnsHomeAndBackOnHomeLeavesTheAppWithoutShowingLogin() {
        launch(AuthSessionState.SignedIn(EMAIL))
        shell.waitForNode(hasText("Top Talent"))
        shell.tapTab(TAB_PROFILE)
        shell.waitForNode(emailOnScreen)

        DialogSystemInput.pressBack()
        shell.awaitHome()
        compose.onNode(hasText(TAB_HOME) and hasClickAction()).assertIsSelected()
        compose.onNodeWithText("Top Talent").assertExists() // same data, no reload
        assertEquals(1, shell.events.calls.get())
        assertEquals(Lifecycle.State.RESUMED, compose.activityRule.scenario.state)

        DialogSystemInput.pressBack()
        shell.awaitActivityLeftForeground()
        assertEquals(0, shell.loginCompositions.get())
    }

    @Test
    fun backFromLoginLeavesTheApp() {
        launch(AuthSessionState.SignedOut)
        compose.onNodeWithTag(LOGIN_TAG).assertIsDisplayed()

        DialogSystemInput.pressBack()

        shell.awaitActivityLeftForeground()
    }

    @Test
    fun everyReturnToTheForegroundValidatesTheSessionButTabSwitchesDoNot() {
        launch(AuthSessionState.SignedIn(EMAIL))
        shell.waitFor { shell.auth.validateCalls.get() == 1 }
        shell.tapTab(TAB_PROFILE)
        shell.waitForNode(emailOnScreen)
        shell.tapTab(TAB_HOME)
        shell.awaitHome()
        assertEquals(1, shell.auth.validateCalls.get())

        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        shell.waitFor { shell.auth.validateCalls.get() == 2 }
        shell.awaitHome() // offline/valid: silently stays in the shell
        assertEquals(1, shell.events.calls.get()) // and the foreground does not reload Home
    }
}
