package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_AWARDS
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_KUDOS
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Kudo detail as a sub-screen of the Kudos tab (F005 A24, A27, DEC-007, FR-285..FR-287; SC-017; F001 header hidden):
 * a card body or "Xem chi tiết" on the tab (Highlight and ALL KUDOS) and on All Kudos opens that Kudos, read once, under
 * the selected Kudos tab and without the shell header; its back and system Back return to the opener where it was,
 * without reloading it; a re-tap of Kudos goes to the tab, another tab leaves both; The detail's own states, card actions and
 * lifecycle (rotation, new session) are in the sibling test classes.
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellKudoDetailTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    private fun comingSoon() = shell.text(R.string.home_coming_soon_snackbar)

    @Test
    fun everyCardEntryOpensItsKudosOnceUnderTheKudosTabWithoutTheHeader() {
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        val entries = listOf<Triple<String, String, () -> Unit>>(
            Triple("Highlight Xem chi tiết", "kudos-1") { compose.onAllNodes(shell.detailButton("Người nhận 1"))[0].performScrollTo().performClick() },
            Triple("ALL KUDOS Xem chi tiết", "kudos-3") { shell.tapCardDetail("Người nhận 3") },
            Triple("ALL KUDOS card body", "kudos-2") { compose.onAllNodes(hasText("Lời cảm ơn số 2")).onLast().performScrollTo().performClick() },
        )

        for ((entry, id, open) in entries) {
            val reads = shell.kudos.detailCalls.get()
            open()

            shell.awaitDetail(id, "Lời cảm ơn số ${id.substringAfter('-')}")
            shell.tab(TAB_KUDOS).assertIsSelected()
            assertEquals("$entry asked more than once", reads + 1, shell.kudos.detailCalls.get())
            assertEquals(0, shell.count(hasText(comingSoon())))
            shell.tapAllKudosBack()
            shell.waitForNode(viewAllKudos)
        }
    }

    @Test
    fun allKudosCardsOpenTheirKudosToo() {
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.openAllKudos()

        shell.tapCardDetail("Người nhận 2")
        shell.awaitDetail("kudos-2", "Lời cảm ơn số 2")
        shell.tapAllKudosBack()
        shell.waitForNode(allKudosList)
        shell.scrollAllKudosTo(3)
        shell.waitForNode(allKudosCard("kudos-4"))
        compose.onNode(allKudosCard("kudos-4")).performClick()

        shell.awaitDetail("kudos-4", "Lời cảm ơn số 4")
        shell.tab(TAB_KUDOS).assertIsSelected()
        assertEquals(listOf("kudos-2", "kudos-4"), shell.kudos.detailIds)
    }

    @Test
    fun aPersonOnACardStaysComingSoonAndOpensNoDetail() {
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()

        compose.onAllNodes(hasText("Người nhận 3")).onLast().performScrollTo().performClick()

        shell.waitFor { shell.count(hasText(comingSoon())) == 1 }
        assertEquals(0, shell.kudos.detailCalls.get())
        compose.onNode(kudoDetailCard).assertDoesNotExist()
    }

    @Test
    fun backFromTheDetailReturnsTheTabWithItsFilterPageAndScrollWithoutReloadingIt() {
        val closers = listOf<Pair<String, () -> Unit>>(
            "top-bar back" to { shell.tapAllKudosBack() },
            "system Back" to { DialogSystemInput.pressBack() },
        )
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.pickKudosFilter(R.string.kudos_filter_hashtag, shell.text(R.string.kudos_filter_hashtag), DEDICATED)
        shell.waitForNode(hasText("1/3"))
        compose.onNodeWithContentDescription(shell.text(R.string.a11y_kudos_next_page)).performClick()
        shell.waitForNode(hasText("2/3"))
        compose.onAllNodes(shell.detailButton("Người nhận 3")).onLast().performScrollTo()
        val scrolled = shell.pageScrollValue()
        val reads = shell.kudos.calls.get()

        for ((closer, close) in closers) {
            shell.tapCardDetail("Người nhận 3")
            shell.awaitDetail("kudos-3", "Lời cảm ơn số 3")

            close()

            shell.waitForNode(viewAllKudos)
            shell.tab(TAB_KUDOS).assertIsSelected()
            compose.onNode(shell.shellHeader()).assertExists()
            assertEquals("$closer lost the tab position", scrolled, shell.pageScrollValue())
            compose.onNodeWithText("2/3").assertExists()
            compose.onNode(shell.kudosFilter(R.string.kudos_filter_hashtag, DEDICATED)).assertExists()
            assertEquals("$closer reloaded the tab", reads, shell.kudos.calls.get())
        }
        assertEquals(closers.size, shell.kudos.detailCalls.get())
    }

    @Test
    fun backFromTheDetailReturnsAllKudosAtTheSameItemWithoutReloadingIt() {
        val closers = listOf<Pair<String, () -> Unit>>(
            "top-bar back" to { shell.tapAllKudosBack() },
            "system Back" to { DialogSystemInput.pressBack() },
        )
        shell.kudos.allKudosPages.feed = allKudosFeed(25)
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.openAllKudos()
        shell.waitForNode(allKudosCard("all-1"))
        shell.scrollAllKudosTo(3) // short of the load-ahead, so no next page is asked for
        compose.waitForIdle()
        val position = shell.pageScrollValue()
        val pages = shell.kudos.allKudosPages.calls.get()

        for ((closer, close) in closers) {
            compose.onNode(allKudosCard("all-4")).performClick()
            shell.awaitDetail("all-4", "Kudos số 4")

            close()

            shell.waitForNode(allKudosList)
            compose.onNode(allKudosCard("all-4")).assertExists()
            compose.onNode(shell.shellHeader()).assertDoesNotExist() // All Kudos has none
            assertEquals("$closer lost the All Kudos position", position, shell.pageScrollValue())
            assertEquals("$closer reloaded All Kudos", pages, shell.kudos.allKudosPages.calls.get())
        }
    }

    @Test
    fun aReTapOfKudosOverAllKudosGoesToTheTabAndAnotherTabLeavesBoth() {
        shell.launch()
        shell.openDetailFromAllKudos("kudos-1", "Lời cảm ơn số 1")

        shell.tapTab(TAB_KUDOS)

        shell.waitForNode(viewAllKudos)
        compose.onNode(allKudosList).assertDoesNotExist()
        compose.onNode(kudoDetailCard).assertDoesNotExist()
        compose.onNode(shell.shellHeader()).assertExists()
        shell.tapCardDetail("Người nhận 2")
        shell.awaitDetail("kudos-2", "Lời cảm ơn số 2")

        shell.openAwardsTab()

        shell.tab(TAB_AWARDS).assertIsSelected()
        compose.onNode(kudoDetailCard).assertDoesNotExist()
        shell.tapTab(TAB_KUDOS)
        shell.waitForNode(viewAllKudos)
        compose.onNode(allKudosList).assertDoesNotExist()
        compose.onNode(kudoDetailCard).assertDoesNotExist()
    }

    private companion object {
        const val DEDICATED = "#Dedicated"
    }
}
