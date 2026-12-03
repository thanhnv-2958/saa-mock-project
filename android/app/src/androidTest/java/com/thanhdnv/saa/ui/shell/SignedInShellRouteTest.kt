package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.ABOUT_AWARD
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.EMAIL
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.LOGIN_TAG
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_HOME
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The signed-in shell in a real window (VN): tabs, Profile, Home scroll and data across tabs, dialog precedence. */
@RunWith(AndroidJUnit4::class)
class SignedInShellRouteTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    private val homeScroll = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
    private val emailOnScreen = hasText(EMAIL) and !hasAnyAncestor(isDialog())

    private fun homeScrollValue(): Float =
        compose.onNode(homeScroll).fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()

    private fun tab(label: String) = compose.onNode(hasText(label) and hasClickAction())

    @Test
    fun profileTabShowsHeaderEmailAndLogoutWithoutTheFab() {
        shell.launch()
        shell.awaitHome()
        tab(TAB_HOME).assertIsSelected()
        compose.onNodeWithContentDescription(shell.text(R.string.a11y_home_fab_pen)).assertIsDisplayed()

        shell.tapTab(TAB_PROFILE)

        shell.waitForNode(emailOnScreen)
        tab(TAB_PROFILE).assertIsSelected()
        compose.onNodeWithContentDescription(shell.text(R.string.a11y_home_signed_in_email, EMAIL)).assertIsDisplayed()
        compose.onNode(hasText(shell.text(R.string.home_logout)) and hasClickAction()).assertIsDisplayed()
        compose.onNodeWithContentDescription(shell.text(R.string.a11y_home_search)).assertIsDisplayed()
        compose.onNodeWithContentDescription(shell.text(R.string.a11y_home_fab_pen)).assertDoesNotExist()
        compose.onNodeWithContentDescription(shell.text(R.string.a11y_home_fab_kudos)).assertDoesNotExist()
        compose.onNodeWithText(ABOUT_AWARD).assertDoesNotExist()
    }

    @Test
    fun tabSwitchesKeepHomeScrollAndDataWithoutReloadOrSessionCheck() {
        shell.launch()
        shell.waitForNode(hasText("Top Talent"))
        shell.waitFor { shell.auth.validateCalls.get() == 1 }
        compose.onNode(homeScroll).performScrollToNode(hasText(shell.text(R.string.home_kudos_title)))
        val scrolled = homeScrollValue()
        assertTrue("Home did not scroll", scrolled > 0f)

        shell.tapTab(TAB_PROFILE)
        shell.waitForNode(emailOnScreen)
        shell.tapTab(TAB_HOME)
        shell.waitForNode(hasText("Top Talent"))

        assertEquals(scrolled, homeScrollValue())
        assertEquals(1, shell.events.calls.get())
        assertEquals(1, shell.awards.calls.get())
        assertEquals(1, shell.auth.validateCalls.get())
    }

    @Test
    fun profileRoundTripDoesNotReloadEitherBlock() {
        shell.launch()
        shell.awaitHome()
        shell.waitFor { shell.events.calls.get() == 1 && shell.awards.calls.get() == 1 }

        shell.tapTab(TAB_PROFILE)
        shell.waitForNode(emailOnScreen)
        shell.tapTab(TAB_HOME)
        shell.awaitHome()
        compose.waitForIdle()

        assertEquals(1, shell.events.calls.get())
        assertEquals(1, shell.awards.calls.get())
    }

    @Test
    fun languageSwitchFromTheHeaderDoesNotReloadEitherBlock() {
        shell.launch()
        shell.awaitHome()
        shell.waitFor { shell.events.calls.get() == 1 && shell.awards.calls.get() == 1 }

        shell.selectLanguage(AppLanguage.EN)
        compose.waitForIdle()

        assertEquals(1, shell.events.calls.get())
        assertEquals(1, shell.awards.calls.get())
        compose.onNodeWithText("Top Talent").assertExists() // the data is still there, only the copy changed
    }

    @Test
    fun pullToRefreshReloadsBothBlocksOnceAndKeepsTheAwardCards() {
        shell.launch()
        shell.awaitHome()
        shell.waitFor { shell.events.calls.get() == 1 && shell.awards.calls.get() == 1 }

        compose.onNode(homeScroll).performTouchInput {
            swipeDown(startY = height * 0.2f, endY = height * 0.9f, durationMillis = 800)
        }

        shell.waitFor { shell.events.calls.get() == 2 && shell.awards.calls.get() == 2 }
        compose.waitForIdle()
        assertEquals(2, shell.events.calls.get())
        assertEquals(2, shell.awards.calls.get())
        shell.waitForNode(hasText("Top Talent"))
        compose.onNodeWithText("MVP").assertExists()
    }

    @Test
    fun saa2025TabOnProfileReturnsHome() {
        shell.launch()
        shell.awaitHome()
        shell.tapTab(TAB_PROFILE)
        shell.waitForNode(emailOnScreen)

        shell.tapTab(TAB_HOME)

        shell.awaitHome()
        tab(TAB_HOME).assertIsSelected()
        compose.onNode(emailOnScreen).assertDoesNotExist()
    }

    @Test
    fun rejectedOnProfileShowsExpiredDialogOverProfileBackIsConsumedOkGoesToLogin() {
        val expired = hasText(shell.text(R.string.session_expired_message))
        shell.launch()
        shell.tapTab(TAB_PROFILE)
        shell.waitForNode(emailOnScreen)

        shell.auth.sessionState.value = AuthSessionState.Rejected(EMAIL)
        shell.waitForNode(expired)
        compose.onNode(emailOnScreen).assertExists()

        DialogSystemInput.pressBack()
        compose.onNode(expired).assertIsDisplayed()
        compose.onNode(emailOnScreen).assertExists() // Back went to the dialog, not to the Profile -> Home handler
        compose.onNodeWithText(ABOUT_AWARD).assertDoesNotExist()

        compose.onNodeWithText(shell.text(R.string.session_expired_ok)).performClick()
        shell.waitForNode(hasTestTag(LOGIN_TAG))
        assertEquals(1, shell.auth.acknowledgeCalls.get())
    }

    @Test
    fun loadErrorPopupHidesWhileTheExpiredDialogShows() {
        val loadError = hasText(shell.text(R.string.home_load_error_message))
        shell.events.result = LoadResult.Failure
        shell.launch()
        shell.waitForNode(loadError)

        shell.auth.sessionState.value = AuthSessionState.Rejected(EMAIL)

        shell.waitForNode(hasText(shell.text(R.string.session_expired_message)))
        compose.onNode(loadError).assertDoesNotExist()
    }

    @Test
    fun loadErrorRetryReloadsOnlyTheFailedBlockAndCloseLeavesTheReloadHint() {
        val loadError = hasText(shell.text(R.string.home_load_error_message))
        shell.events.result = LoadResult.Failure
        shell.launch()
        shell.waitForNode(loadError)

        compose.onNodeWithText(shell.text(R.string.home_load_error_retry)).performClick()
        shell.waitFor { shell.events.calls.get() == 2 }
        shell.waitForNode(loadError) // failed again: the popup is back
        assertEquals(1, shell.awards.calls.get())

        compose.onNodeWithText(shell.text(R.string.home_load_error_close)).performClick()
        compose.onNode(loadError).assertDoesNotExist()
        compose.onNodeWithText(shell.text(R.string.home_reload_hint)).assertExists()
        compose.onNodeWithText("Top Talent").assertExists() // the awards block kept its data
    }
}
