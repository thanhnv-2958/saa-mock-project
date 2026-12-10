package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.kudos.HeartWriteResult
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.EMAIL
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.LOGIN_TAG
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_HOME
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_KUDOS
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Dialogs, toasts and the session on the Kudos tab (F001 BR-005, BR-006, DEC-013; F005 A1-A3; F006 FR-604; F002 SC-014):
 * a block's load-error popup shows on Kudos only and under the session-expired dialog; a failed heart is one error
 * toast; a language switch sends no request; a new session starts Kudos over without filter, on page 1, at the top.
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellKudosDialogsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    private val loadError get() = hasText(shell.text(R.string.home_load_error_message))

    @Test
    fun aFailingKudosBlockShowsItsPopupOnKudosOnlyAndCloseLeavesTheHint() {
        shell.kudos.spotlight = LoadResult.Failure
        shell.launch()
        shell.awaitHome()

        shell.openKudosTab()
        shell.waitForNode(loadError)
        shell.tapTab(TAB_HOME)
        shell.awaitHome()
        compose.onNode(loadError).assertDoesNotExist()
        shell.tapTab(TAB_KUDOS)
        shell.waitForNode(loadError)

        compose.onNodeWithText(shell.text(R.string.home_load_error_close)).performClick()

        compose.onNode(loadError).assertDoesNotExist()
        compose.onNodeWithText(shell.text(R.string.home_reload_hint)).assertExists()
        assertEquals("Highlight and All Kudos lost their cards", 2, shell.count(kudosLoaded))
        assertEquals(KUDOS_OPEN_READS, shell.kudos.calls.get())
    }

    @Test
    fun aRejectedSessionOnKudosShowsOnlyTheExpiredDialogWhichKeepsBack() {
        val expired = hasText(shell.text(R.string.session_expired_message))
        shell.kudos.stats = LoadResult.Failure
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.waitForNode(loadError)

        shell.auth.sessionState.value = AuthSessionState.Rejected(EMAIL)

        shell.waitForNode(expired)
        compose.onNode(loadError).assertDoesNotExist()
        DialogSystemInput.pressBack()
        compose.onNode(expired).assertIsDisplayed()
        shell.tab(TAB_KUDOS).assertIsSelected() // Back went to the dialog, not to the Kudos -> Home handler
        compose.onNodeWithText(shell.text(R.string.session_expired_ok)).performClick()
        shell.waitForNode(hasTestTag(LOGIN_TAG))
    }

    @Test
    fun aFailedHeartShowsOneErrorToastAndTheHeartStaysAsItWas() {
        shell.kudosHearts.result = HeartWriteResult.Failure
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        val firstHeart = shell.heartDescription(count = 9, state = R.string.a11y_kudos_heart_off) // Kudos 1

        compose.onAllNodes(hasContentDescription(firstHeart))[0].performClick()

        val error = shell.text(R.string.kudos_heart_error_toast)
        shell.waitFor { shell.count(hasText(error)) == 1 }
        shell.letSnackbarTimeOut(error)
        assertEquals(1, shell.kudosHearts.calls.get())
        shell.waitForNode(hasContentDescription(firstHeart))
    }

    @Test
    fun aLanguageSwitchOnKudosKeepsTheFilterAndSendsNoRequest() {
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.pickKudosFilter(R.string.kudos_filter_department, shell.text(R.string.kudos_filter_department), "CEVC1")
        val reads = shell.kudos.calls.get()

        shell.selectLanguage(AppLanguage.EN)

        shell.waitForNode(shell.kudosFilter(R.string.kudos_filter_department, "CEVC1")) // the EN description
        assertEquals(2, shell.count(kudosLoaded)) // Kudos 1 still in Highlight and in All Kudos
        assertEquals(reads, shell.kudos.calls.get())
    }

    @Test
    fun signingOutAndInStartsKudosOverWithoutFilterOnPageOneAtTheTop() {
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.pickKudosFilter(R.string.kudos_filter_hashtag, shell.text(R.string.kudos_filter_hashtag), "#Inspring")
        compose.onNodeWithContentDescription(shell.text(R.string.a11y_kudos_next_page)).performClick()
        shell.waitForNode(hasText("2/2"))
        shell.scrollKudosDown()
        val reads = shell.kudos.calls.get()

        shell.auth.sessionState.value = AuthSessionState.SignedOut
        shell.waitForNode(hasTestTag(LOGIN_TAG))
        shell.auth.sessionState.value = AuthSessionState.SignedIn(EMAIL)
        shell.awaitHome()
        shell.tab(TAB_HOME).assertIsSelected()
        assertEquals("Kudos loaded before its tab opened", reads, shell.kudos.calls.get())
        shell.openKudosTab()

        val placeholder = shell.text(R.string.kudos_filter_hashtag)
        compose.onNode(shell.kudosFilter(R.string.kudos_filter_hashtag, placeholder)).assertExists()
        compose.onNodeWithText("1/5").assertExists()
        assertEquals(0f, shell.pageScrollValue())
        assertEquals(reads + KUDOS_OPEN_READS, shell.kudos.calls.get())
    }
}
