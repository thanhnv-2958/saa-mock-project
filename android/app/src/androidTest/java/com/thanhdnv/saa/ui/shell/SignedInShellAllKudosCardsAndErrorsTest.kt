package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.EMAIL
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.LOGIN_TAG
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_KUDOS
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The cards and errors of All Kudos in the shell (F005 FR-273, FR-274, FR-277, FR-278; F006 BR-009; F001 dialog order):
 * a heart there shows on the same Kudos of the tab; a card hashtag is "Sắp ra mắt" and never a filter; Copy Link is the
 * toast; a failed first page is All Kudos's own popup, then the hint after Close; a failed later page is one load-error
 * toast with no popup; a rejected session shows only the expired dialog; leaving drops a page in flight, no toast.
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellAllKudosCardsAndErrorsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    private val loadError get() = hasText(shell.text(R.string.home_load_error_message))
    private val closeButton get() = hasText(shell.text(R.string.home_load_error_close)) and hasClickAction()

    private fun openAllKudosFromTheTab(feed: Int? = null) {
        feed?.let { shell.kudos.allKudosPages.feed = allKudosFeed(it) }
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.openAllKudos()
    }

    @Test
    fun aHeartOnAllKudosShowsOnTheSameKudosOfTheTab() {
        openAllKudosFromTheTab()
        val before = shell.heartDescription(count = 9, state = R.string.a11y_kudos_heart_off) // Kudos 1
        val after = shell.heartDescription(count = 10, state = R.string.a11y_kudos_heart_on)

        compose.onNode(hasContentDescription(before) and hasAnyAncestor(allKudosCard("kudos-1"))).performClick()
        shell.waitForNode(hasContentDescription(after))
        shell.tapAllKudosBack()

        shell.waitForNode(viewAllKudos)
        assertTrue("the tab lost the new heart", shell.count(hasContentDescription(after)) > 0)
        assertEquals(0, shell.count(hasContentDescription(before)))
        assertEquals(1, shell.kudosHearts.calls.get())
    }

    @Test
    fun aCardHashtagShowsComingSoonAndNeverTheTabFilter() {
        openAllKudosFromTheTab()
        val reads = shell.kudos.calls.get()
        val comingSoon = shell.text(R.string.home_coming_soon_snackbar)

        // The hashtag is a link inside the card's text: tap its first letters, not the card around it.
        compose.onAllNodes(hasText("#Dedicated") and hasAnyAncestor(allKudosList), useUnmergedTree = true)[0]
            .performTouchInput { click(Offset(8.dp.toPx(), centerY)) }

        shell.waitFor { shell.count(hasText(comingSoon)) == 1 }
        compose.onNode(allKudosList).assertExists()
        shell.tapAllKudosBack()
        shell.waitForNode(viewAllKudos)
        val placeholder = shell.text(R.string.kudos_filter_hashtag)
        compose.onNode(shell.kudosFilter(R.string.kudos_filter_hashtag, placeholder)).assertExists()
        assertEquals("the hashtag reloaded the tab", reads, shell.kudos.calls.get())
    }

    @Test
    fun copyLinkOnAllKudosShowsTheToast() {
        openAllKudosFromTheTab()
        val copied = shell.text(R.string.kudos_link_copied_toast)

        compose.onNode(hasContentDescription(shell.text(R.string.a11y_kudos_copy_link, "Người nhận 1")) and hasClickAction())
            .performClick()

        shell.waitFor { shell.count(hasText(copied)) == 1 }
    }

    @Test
    fun aFailedFirstPageIsAllKudosOwnPopupAndCloseLeavesTheHintRetryLoads() {
        shell.kudos.allKudosPages.failFirstPage = true
        openAllKudosFromTheTab()
        shell.waitForNode(loadError)

        compose.onNode(closeButton).performClick()

        compose.onNode(loadError).assertDoesNotExist()
        compose.onNodeWithText(shell.text(R.string.home_reload_hint)).assertExists()
        shell.tapAllKudosBack()
        shell.waitForNode(viewAllKudos)
        compose.onNode(loadError).assertDoesNotExist()
        compose.onNodeWithText(shell.text(R.string.home_reload_hint)).assertDoesNotExist()
        shell.openAllKudos()
        shell.waitForNode(loadError)
        shell.kudos.allKudosPages.failFirstPage = false
        compose.onNodeWithText(shell.text(R.string.home_load_error_retry)).performClick()
        shell.waitForNode(allKudosCard("kudos-1"))
        assertEquals(3, shell.kudos.allKudosPages.calls.get())
    }

    @Test
    fun aFailedLaterPageIsOneLoadErrorToastWithoutAPopupAndTheCardsStay() {
        shell.kudos.allKudosPages.failNextPages = true
        openAllKudosFromTheTab(feed = 25)
        shell.waitForNode(allKudosCard("all-1"))

        shell.scrollAllKudosTo(9)

        shell.waitFor { shell.count(loadError) == 1 }
        compose.onNode(closeButton).assertDoesNotExist()
        compose.onNode(allKudosCard("all-10")).assertExists()
        shell.letSnackbarTimeOut(shell.text(R.string.home_load_error_message))
        assertEquals("staying at the end asked again", 2, shell.kudos.allKudosPages.calls.get())
    }

    @Test
    fun aRejectedSessionOnAllKudosShowsOnlyTheExpiredDialog() {
        val expired = hasText(shell.text(R.string.session_expired_message))
        shell.kudos.allKudosPages.failFirstPage = true
        openAllKudosFromTheTab()
        shell.waitForNode(loadError)

        shell.auth.sessionState.value = AuthSessionState.Rejected(EMAIL)

        shell.waitForNode(expired)
        compose.onNode(loadError).assertDoesNotExist()
        shell.tab(TAB_KUDOS).assertIsSelected()
        compose.onNodeWithText(shell.text(R.string.session_expired_ok)).performClick()
        shell.waitForNode(hasTestTag(LOGIN_TAG))
    }

    @Test
    fun leavingWhileALaterPageLoadsDropsItAndNoToastFollows() {
        openAllKudosFromTheTab(feed = 25)
        shell.waitForNode(allKudosCard("all-1"))
        val gate = CompletableDeferred<Unit>()
        shell.kudos.allKudosPages.gate = gate
        shell.kudos.allKudosPages.failNextPages = true
        shell.scrollAllKudosTo(9)
        shell.waitForNode(hasTestTag("allKudosLoadingMore"))

        shell.tapAllKudosBack()

        shell.waitForNode(viewAllKudos)
        shell.waitFor { shell.kudos.allKudosPages.cancelled.get() == 1 }
        gate.complete(Unit)
        shell.kudos.allKudosPages.gate = null
        compose.waitForIdle()
        assertEquals(0, shell.count(loadError))
        shell.openAllKudos()
        shell.waitForNode(allKudosCard("all-1"))
        assertEquals("a dropped page showed its toast on the next open", 0, shell.count(loadError))
    }
}
