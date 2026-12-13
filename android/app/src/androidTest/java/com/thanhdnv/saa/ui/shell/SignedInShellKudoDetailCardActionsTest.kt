package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.kudos.HeartWriteResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Kudo detail's card actions in the shell (F005 FR-286, FR-287, A25; F006 BR-009): a heart there shows on the same
 * Kudos of All Kudos and of the tab after Back; a failed heart is one error toast; sender, receiver and a hashtag are
 * "Sắp ra mắt" and never a filter nor a second detail; Copy Link is the toast.
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellKudoDetailCardActionsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    private val comingSoon get() = shell.text(R.string.home_coming_soon_snackbar)

    @Test
    fun aHeartOnTheDetailShowsOnAllKudosAndOnTheTabAfterBack() {
        shell.launch()
        shell.openDetailFromAllKudos("kudos-1", "Lời cảm ơn số 1")
        val before = shell.heartDescription(count = 9, state = R.string.a11y_kudos_heart_off)
        val after = shell.heartDescription(count = 10, state = R.string.a11y_kudos_heart_on)

        compose.onNode(hasContentDescription(before) and hasAnyAncestor(kudoDetailCard)).performClick()
        shell.waitForNode(hasContentDescription(after) and hasAnyAncestor(kudoDetailCard))
        shell.tapAllKudosBack()

        shell.waitForNode(allKudosCard("kudos-1"))
        compose.onNode(hasContentDescription(after) and hasAnyAncestor(allKudosCard("kudos-1"))).assertExists()
        shell.tapAllKudosBack()
        shell.waitForNode(viewAllKudos)
        assertTrue("the tab lost the new heart", shell.count(hasContentDescription(after)) > 0)
        assertEquals(0, shell.count(hasContentDescription(before)))
        assertEquals(1, shell.kudosHearts.calls.get())
        assertEquals("a heart reloaded the detail", 1, shell.kudos.detailCalls.get())
    }

    @Test
    fun aFailedHeartOnTheDetailShowsOneErrorToastAndTheHeartStaysAsItWas() {
        shell.kudosHearts.result = HeartWriteResult.Failure
        shell.launch()
        shell.openDetailFromTheTab(1)
        val before = shell.heartDescription(count = 9, state = R.string.a11y_kudos_heart_off)

        compose.onNode(hasContentDescription(before) and hasAnyAncestor(kudoDetailCard)).performClick()

        val error = shell.text(R.string.kudos_heart_error_toast)
        shell.waitFor { shell.count(hasText(error)) == 1 }
        shell.letSnackbarTimeOut(error)
        assertEquals(1, shell.kudosHearts.calls.get())
        compose.onNode(hasContentDescription(before) and hasAnyAncestor(kudoDetailCard)).assertExists()
    }

    @Test
    fun copyLinkOnTheDetailShowsTheToast() {
        shell.launch()
        shell.openDetailFromTheTab(2)
        val copied = shell.text(R.string.kudos_link_copied_toast)

        compose.onNode(hasContentDescription(shell.text(R.string.a11y_kudos_copy_link, "Người nhận 2")) and hasClickAction())
            .performClick()

        shell.waitFor { shell.count(hasText(copied)) == 1 }
    }

    @Test
    fun aHashtagOnTheDetailShowsComingSoonAndNeverTheTabFilter() {
        shell.launch()
        shell.openDetailFromTheTab(1)
        val reads = shell.kudos.calls.get()

        // The hashtag is a link inside the card's text: tap its first letters, not the card around it.
        compose.onAllNodes(hasText("#Dedicated") and hasAnyAncestor(kudoDetailCard), useUnmergedTree = true)[0]
            .performTouchInput { click(Offset(8.dp.toPx(), centerY)) }

        shell.waitFor { shell.count(hasText(comingSoon)) == 1 }
        compose.onNode(kudoDetailCard).assertExists()
        shell.tapAllKudosBack()
        shell.waitForNode(viewAllKudos)
        val placeholder = shell.text(R.string.kudos_filter_hashtag)
        compose.onNode(shell.kudosFilter(R.string.kudos_filter_hashtag, placeholder)).assertExists()
        assertEquals("the hashtag reloaded the tab", reads, shell.kudos.calls.get())
    }

    @Test
    fun theSenderAndTheReceiverOnTheDetailShowComingSoonAndOpenNothing() {
        shell.launch()
        shell.openDetailFromTheTab(1)

        for (name in listOf("Người gửi 1", "Người nhận 1")) {
            compose.onNode(hasText(name) and hasAnyAncestor(kudoDetailCard)).performScrollTo().performClick()

            shell.waitFor { shell.count(hasText(comingSoon)) == 1 }
            shell.letSnackbarTimeOut(comingSoon)
        }
        compose.onNode(kudoDetailCard).assertExists()
        assertEquals(1, shell.kudos.detailCalls.get())
    }
}
