package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.EMAIL
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.LOGIN_TAG
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_KUDOS
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Kudo detail's own states in the shell (F005 SM-004, DEC-006, FR-285, FR-289; SC-017; F001 dialog order): the spinner
 * while the Kudos loads; a failed read is the detail's own popup (Retry loads, Close leaves the hint, a pull reloads) and
 * never the tab's; a Kudos that is gone is the not-found text with no popup, and a pull asks again; a rejected session
 * shows only the expired dialog.
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellKudoDetailStatesTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    private val loadError get() = hasText(shell.text(R.string.home_load_error_message))
    private val closeButton get() = hasText(shell.text(R.string.home_load_error_close)) and hasClickAction()
    private val hint get() = hasText(shell.text(R.string.home_reload_hint))

    /** Kudos tab open, then the detail of Kudos 3 asked for from its ALL KUDOS list: no wait for the card. */
    private fun tapKudos3OnTheTab() {
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.tapCardDetail("Người nhận 3")
    }

    private fun pull() = compose.onNode(kudoDetailScroll).performTouchInput { swipeDown() }

    @Test
    fun theSpinnerShowsWhileTheKudosLoadsThenTheCardReplacesIt() {
        val gate = CompletableDeferred<Unit>()
        shell.kudos.detailGate = gate
        tapKudos3OnTheTab()

        shell.waitForNode(hasContentDescription(shell.text(R.string.a11y_home_loading)))
        compose.onNode(kudoDetailCard).assertDoesNotExist()
        compose.onNode(shell.shellHeader()).assertDoesNotExist()
        gate.complete(Unit)

        shell.waitForNode(detailText("Lời cảm ơn số 3"))
    }

    @Test
    fun aFailedReadIsTheDetailsOwnPopupRetryLoadsAndTheTabKeepsNone() {
        shell.kudos.failDetail = true
        tapKudos3OnTheTab()
        shell.waitFor { shell.count(loadError) == 1 }
        compose.onNode(kudoDetailCard).assertDoesNotExist()

        shell.kudos.failDetail = false
        compose.onNodeWithText(shell.text(R.string.home_load_error_retry)).performClick()

        shell.waitForNode(detailText("Lời cảm ơn số 3"))
        compose.onNode(loadError).assertDoesNotExist()
        assertEquals(listOf("kudos-3", "kudos-3"), shell.kudos.detailIds)
        shell.tapAllKudosBack()
        shell.waitForNode(viewAllKudos)
        compose.onNode(loadError).assertDoesNotExist()
    }

    @Test
    fun closingTheFailedPopupLeavesTheHintAndAPullReloads() {
        shell.kudos.failDetail = true
        tapKudos3OnTheTab()
        shell.waitFor { shell.count(loadError) == 1 }

        compose.onNode(closeButton).performClick()

        compose.onNode(loadError).assertDoesNotExist()
        compose.onNode(hint).assertExists()
        shell.kudos.failDetail = false
        pull()
        shell.waitForNode(detailText("Lời cảm ơn số 3"))
        compose.onNode(hint).assertDoesNotExist()
        assertEquals(2, shell.kudos.detailCalls.get())
    }

    @Test
    fun aKudosThatIsGoneShowsTheNotFoundTextWithoutAPopupAndAPullAsksAgain() {
        shell.kudos.goneKudos += "kudos-3"
        tapKudos3OnTheTab()

        shell.waitForNode(kudoDetailNotFound)
        compose.onNodeWithText(shell.text(R.string.kudo_detail_not_found)).assertExists()
        compose.onNode(loadError).assertDoesNotExist()
        compose.onNode(kudoDetailCard).assertDoesNotExist()
        shell.tab(TAB_KUDOS).assertIsSelected()
        shell.kudos.goneKudos.clear()

        pull()

        shell.waitForNode(detailText("Lời cảm ơn số 3"))
        assertEquals(2, shell.kudos.detailCalls.get())
    }

    @Test
    fun aRejectedSessionOnTheDetailShowsOnlyTheExpiredDialog() {
        val expired = hasText(shell.text(R.string.session_expired_message))
        shell.kudos.failDetail = true
        tapKudos3OnTheTab()
        shell.waitFor { shell.count(loadError) == 1 }

        shell.auth.sessionState.value = AuthSessionState.Rejected(EMAIL)

        shell.waitForNode(expired)
        compose.onNode(loadError).assertDoesNotExist()
        shell.tab(TAB_KUDOS).assertIsSelected()
        compose.onNodeWithText(shell.text(R.string.session_expired_ok)).performClick()
        shell.waitForNode(hasTestTag(LOGIN_TAG))
    }
}
