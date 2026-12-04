package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.EMAIL
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.LOGIN_TAG
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_AWARDS
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_HOME
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_PROFILE
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Dialogs and the session on the Awards tab (F001 BR-005, DEC-012; F004 A11): each tab's load-error popup shows on that
 * tab only, under the session-expired dialog; a new session starts Awards over from the first award at the top.
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellAwardsDialogsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    private val loadError get() = hasText(shell.text(R.string.home_load_error_message))

    @Test
    fun anAwardsLoadErrorShowsItsPopupOnAwardsOnlyAndCloseLeavesTheHint() {
        shell.awardsScreen.result = LoadResult.Failure
        shell.launch()
        shell.awaitHome()
        compose.onNode(loadError).assertDoesNotExist()

        shell.tapTab(TAB_AWARDS)
        shell.waitForNode(loadError)
        compose.onNodeWithText(shell.text(R.string.home_load_error_retry)).performClick()
        shell.waitFor { shell.awardsScreen.calls.get() == 2 }
        shell.waitForNode(loadError) // failed again: the popup is back
        compose.onNodeWithText(shell.text(R.string.home_load_error_close)).performClick()

        compose.onNode(loadError).assertDoesNotExist()
        compose.onNodeWithText(shell.text(R.string.home_reload_hint)).assertExists()
        shell.tapTab(TAB_HOME)
        shell.awaitHome()
        compose.onNode(loadError).assertDoesNotExist()
        assertEquals(1, shell.events.calls.get())
        assertEquals(1, shell.awards.calls.get())
    }

    @Test
    fun aHomeLoadErrorNeverShowsOnAwards() {
        shell.events.result = LoadResult.Failure
        val eventAnswer = CompletableDeferred<Unit>().also { shell.eventGate = it }
        shell.launch()
        shell.awaitHome()
        shell.openAwardsTab()

        eventAnswer.complete(Unit) // Home's event fails while Awards is on screen
        shell.waitFor { shell.events.calls.get() == 1 }
        compose.waitForIdle()

        compose.onNode(loadError).assertDoesNotExist()
        shell.tapTab(TAB_HOME)
        shell.waitForNode(loadError) // it is Home's popup
    }

    @Test
    fun signingOutAndInStartsAwardsOverFromTheFirstAwardAtTheTopLoadedOnOpen() {
        shell.launch()
        shell.awaitHome()
        shell.openAwardsTab()
        shell.chooseAward("Top Talent", "MVP")
        val logout = hasText(shell.text(R.string.home_logout)) and hasClickAction()
        shell.tapTab(TAB_PROFILE)
        compose.onNode(logout and !hasAnyAncestor(isDialog())).performClick()
        compose.onNode(logout and hasAnyAncestor(isDialog())).performClick()
        shell.waitForNode(hasTestTag(LOGIN_TAG))

        shell.auth.sessionState.value = AuthSessionState.SignedIn(EMAIL)
        shell.awaitHome()
        shell.tab(TAB_HOME).assertIsSelected()
        assertEquals(1, shell.awardsScreen.calls.get()) // not before the tab opens
        shell.tapTab(TAB_AWARDS)

        shell.waitForNode(awardHeading("Top Talent"))
        assertEquals(0f, shell.pageScrollValue())
        assertEquals(2, shell.awardsScreen.calls.get())
    }

    @Test
    fun aRejectedSessionOnAwardsShowsOnlyTheExpiredDialogWhichKeepsBack() {
        val expired = hasText(shell.text(R.string.session_expired_message))
        shell.awardsScreen.result = LoadResult.Failure
        shell.launch()
        shell.awaitHome()
        shell.tapTab(TAB_AWARDS)
        shell.waitForNode(loadError)

        shell.auth.sessionState.value = AuthSessionState.Rejected(EMAIL)

        shell.waitForNode(expired)
        compose.onNode(loadError).assertDoesNotExist()
        DialogSystemInput.pressBack()
        compose.onNode(expired).assertIsDisplayed()
        shell.tab(TAB_AWARDS).assertIsSelected() // Back went to the dialog, not to the Awards -> Home handler
        compose.onNodeWithText(shell.text(R.string.session_expired_ok)).performClick()
        shell.waitForNode(hasTestTag(LOGIN_TAG))
    }
}
