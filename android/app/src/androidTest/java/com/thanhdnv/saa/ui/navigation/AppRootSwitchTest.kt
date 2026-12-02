package com.thanhdnv.saa.ui.navigation

import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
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
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.language.ProvideAppLocale
import com.thanhdnv.saa.ui.home.DialogSystemInput
import com.thanhdnv.saa.ui.home.HomeViewModel
import com.thanhdnv.saa.ui.theme.SaaTheme
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The root follows the session in a real Activity window (JA texts), and Back never crosses Login and Home. */
@RunWith(AndroidJUnit4::class)
class AppRootSwitchTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val loginCompositions = AtomicInteger()
    private lateinit var repository: FakeSessionAuthRepository

    private val homeLogoutButton = hasText(LOGOUT) and hasClickAction() and !hasAnyAncestor(isDialog())
    private val dialogLogoutButton = hasText(LOGOUT) and hasAnyAncestor(isDialog())

    private fun launch(initial: AuthSessionState) {
        repository = FakeSessionAuthRepository(initial)
        val rootViewModel = AppRootViewModel(repository)
        val homeViewModelFactory = viewModelFactory { initializer { HomeViewModel(repository) } }
        compose.setContent {
            ProvideAppLocale(AppLanguage.JA) {
                SaaTheme {
                    AppRoot(
                        viewModel = rootViewModel,
                        loginContent = {
                            SideEffect { loginCompositions.incrementAndGet() }
                            Box(Modifier.fillMaxSize().testTag(LOGIN_TAG))
                        },
                        homeViewModelFactory = homeViewModelFactory,
                    )
                }
            }
        }
    }

    private fun waitFor(condition: () -> Boolean) = compose.waitUntil(TIMEOUT_MS, condition)

    private fun waitForNode(matcher: SemanticsMatcher) =
        waitFor { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun signInShowsHomeAndExpiredOkReturnsToLogin() {
        launch(AuthSessionState.SignedOut)
        compose.onNodeWithTag(LOGIN_TAG).assertIsDisplayed()

        repository.sessionState.value = AuthSessionState.SignedIn(EMAIL)
        waitForNode(homeLogoutButton)
        compose.onNodeWithText(EMAIL).assertIsDisplayed()
        compose.onNodeWithContentDescription("$EMAIL でログイン中").assertExists()
        compose.onNodeWithTag(LOGIN_TAG).assertDoesNotExist()

        repository.sessionState.value = AuthSessionState.Rejected(EMAIL)
        waitForNode(hasText(EXPIRED_MESSAGE))
        compose.onNodeWithText(EMAIL).assertExists() // Home stays underneath until OK

        compose.onNodeWithText(OK).performClick()
        waitForNode(hasTestTag(LOGIN_TAG))
        assertEquals(1, repository.acknowledgeCalls.get())
        compose.onNodeWithText(EMAIL).assertDoesNotExist()
    }

    @Test
    fun logoutAsksFirstCancelStaysConfirmReturnsToLogin() {
        launch(AuthSessionState.SignedIn(EMAIL))
        waitForNode(homeLogoutButton)

        compose.onNode(homeLogoutButton).performClick()
        compose.onNodeWithText(CONFIRM_MESSAGE).assertIsDisplayed()
        compose.onNodeWithText(CANCEL).performClick()
        compose.onNodeWithText(CONFIRM_MESSAGE).assertDoesNotExist()
        compose.onNodeWithText(EMAIL).assertIsDisplayed()
        assertEquals(0, repository.signOutCalls.get())

        compose.onNode(homeLogoutButton).performClick()
        compose.onNode(dialogLogoutButton).performClick()
        waitForNode(hasTestTag(LOGIN_TAG))
        assertEquals(1, repository.signOutCalls.get())
        compose.onNodeWithText(EMAIL).assertDoesNotExist()
    }

    @Test
    fun backFromHomeLeavesTheAppInsteadOfShowingLogin() {
        launch(AuthSessionState.SignedIn(EMAIL))
        waitForNode(homeLogoutButton)

        DialogSystemInput.pressBack()

        awaitActivityLeftForeground()
        assertEquals(0, loginCompositions.get())
    }

    @Test
    fun backFromLoginLeavesTheApp() {
        launch(AuthSessionState.SignedOut)
        compose.onNodeWithTag(LOGIN_TAG).assertIsDisplayed()

        DialogSystemInput.pressBack()

        awaitActivityLeftForeground()
    }

    @Test
    fun everyReturnToTheForegroundValidatesTheSession() {
        launch(AuthSessionState.SignedIn(EMAIL))
        waitFor { repository.validateCalls.get() == 1 }

        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        waitFor { repository.validateCalls.get() == 2 }
        compose.onNodeWithText(EMAIL).assertIsDisplayed() // offline/valid: silently stays on Home
    }

    /** Finished, or moved to the background: either way the app is gone and nothing was shown behind Home. */
    private fun awaitActivityLeftForeground() {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT_MS
        while (compose.activityRule.scenario.state.isAtLeast(Lifecycle.State.STARTED)) {
            check(SystemClock.uptimeMillis() < deadline) { "Back did not leave the app" }
            SystemClock.sleep(POLL_MS)
        }
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
        const val POLL_MS = 50L
        const val LOGIN_TAG = "login-content"
        const val EMAIL = "sunner@sun-asterisk.com"
        const val LOGOUT = "ログアウト"
        const val CONFIRM_MESSAGE = "ログアウトしますか？"
        const val CANCEL = "キャンセル"
        const val EXPIRED_MESSAGE = "セッションの有効期限が切れました。もう一度ログインしてください。"
        const val OK = "OK"
    }
}
