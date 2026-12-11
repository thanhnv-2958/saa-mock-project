package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.EMAIL
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.LOGIN_TAG
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_AWARDS
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_HOME
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_KUDOS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * All Kudos as a sub-screen of the Kudos tab (F005 A19, A22, DEC-005, FR-103, FR-104, FR-271; SC-011, SC-012): "View all
 * Kudos" opens it under the selected Kudos tab without the shell header and asks for page 1 once; its back, system Back
 * and a re-tap of Kudos return to the tab where it was, without reloading it; another tab leaves it; every open starts
 * at the top from page 1; a rotation reloads nothing; a new session starts with it closed.
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellAllKudosTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    private fun comingSoon() = shell.text(R.string.home_coming_soon_snackbar)

    @Test
    fun viewAllKudosOpensAllKudosUnderTheKudosTabWithoutTheShellHeaderAndAsksPageOneOnce() {
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        compose.onNode(shell.shellHeader()).assertExists()

        shell.openAllKudos()

        shell.waitForNode(allKudosCard("kudos-1"))
        shell.tab(TAB_KUDOS).assertIsSelected()
        compose.onNodeWithText("All Kudos").assertExists()
        compose.onNode(shell.shellHeader()).assertDoesNotExist()
        assertEquals("View all Kudos showed the toast", 0, shell.count(hasText(comingSoon())))
        assertEquals(1, shell.kudos.allKudosPages.calls.get())
        assertNull(shell.kudos.allKudosPages.cursors.single())
    }

    @Test
    fun itsBackSystemBackAndAReTapOfKudosReturnToTheTabWhereItWasWithoutReloadingIt() {
        val closers = listOf<Pair<String, () -> Unit>>(
            "top-bar back" to { shell.tapAllKudosBack() },
            "system Back" to { DialogSystemInput.pressBack() },
            "Kudos re-tap" to { shell.tapTab(TAB_KUDOS) },
        )
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.pickKudosFilter(R.string.kudos_filter_hashtag, shell.text(R.string.kudos_filter_hashtag), DEDICATED)
        shell.waitForNode(hasText("1/3")) // Kudos 1, 3 and 5 carry #Dedicated
        compose.onNodeWithContentDescription(shell.text(R.string.a11y_kudos_next_page)).performClick()
        shell.waitForNode(hasText("2/3"))
        compose.onNode(viewAllKudos).performScrollTo()
        val scrolled = shell.pageScrollValue()
        val reads = shell.kudos.calls.get()

        for ((closer, close) in closers) {
            shell.openAllKudos()

            close()

            shell.waitForNode(viewAllKudos)
            compose.onNode(allKudosList).assertDoesNotExist()
            shell.tab(TAB_KUDOS).assertIsSelected()
            compose.onNode(shell.shellHeader()).assertExists()
            assertEquals("$closer lost the tab position", scrolled, shell.pageScrollValue())
            compose.onNodeWithText("2/3").assertExists()
            compose.onNode(shell.kudosFilter(R.string.kudos_filter_hashtag, DEDICATED)).assertExists()
            assertEquals("$closer reloaded the tab", reads, shell.kudos.calls.get())
        }
        assertEquals(closers.size, shell.kudos.allKudosPages.calls.get())
    }

    @Test
    fun anotherTabLeavesAllKudosAndKudosThenOpensTheTab() {
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.openAllKudos()

        shell.openAwardsTab()
        shell.tab(TAB_AWARDS).assertIsSelected()
        compose.onNode(allKudosList).assertDoesNotExist()
        shell.tapTab(TAB_KUDOS)

        shell.waitForNode(viewAllKudos)
        compose.onNode(allKudosList).assertDoesNotExist()
        compose.onNode(shell.shellHeader()).assertExists()
        assertEquals(1, shell.kudos.allKudosPages.calls.get())
    }

    @Test
    fun everyOpenStartsAtTheTopFromPageOne() {
        shell.kudos.allKudosPages.feed = allKudosFeed(25)
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.openAllKudos()
        shell.waitForNode(allKudosCard("all-1"))
        shell.scrollAllKudosTo(9)
        assertTrue("the list did not scroll", shell.pageScrollValue() > 0f)
        shell.tapAllKudosBack()
        shell.waitForNode(viewAllKudos)
        val requests = shell.kudos.allKudosPages.calls.get()

        shell.openAllKudos()

        shell.waitForNode(allKudosCard("all-1"))
        assertEquals(0f, shell.pageScrollValue())
        assertEquals(requests + 1, shell.kudos.allKudosPages.calls.get())
        assertNull("the reopen did not ask for page 1", shell.kudos.allKudosPages.cursors.last())
    }

    @Test
    fun aRotationKeepsAllKudosOpenWhereItWasWithoutAnyRequest() {
        val restoration = StateRestorationTester(compose)
        shell.restoration = restoration
        shell.kudos.allKudosPages.feed = allKudosFeed(25)
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.openAllKudos()
        shell.waitForNode(allKudosCard("all-1"))
        shell.scrollAllKudosTo(2) // short of the load-ahead, so no next page is asked for
        compose.waitForIdle()
        val position = shell.pageScrollValue()
        val pages = shell.kudos.allKudosPages.calls.get()
        val reads = shell.kudos.calls.get()

        restoration.emulateSavedInstanceStateRestore()

        shell.waitForNode(allKudosList)
        shell.tab(TAB_KUDOS).assertIsSelected()
        compose.onNode(shell.shellHeader()).assertDoesNotExist()
        assertEquals(position, shell.pageScrollValue())
        assertEquals(pages, shell.kudos.allKudosPages.calls.get())
        assertEquals(reads, shell.kudos.calls.get())
    }

    @Test
    fun aNewSessionStartsWithAllKudosClosed() {
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.openAllKudos()

        shell.auth.sessionState.value = AuthSessionState.SignedOut
        shell.waitForNode(hasTestTag(LOGIN_TAG))
        shell.auth.sessionState.value = AuthSessionState.SignedIn(EMAIL)
        shell.awaitHome()
        shell.tab(TAB_HOME).assertIsSelected()
        shell.openKudosTab()

        compose.onNode(viewAllKudos).assertExists()
        compose.onNode(allKudosList).assertDoesNotExist()
        assertEquals(1, shell.kudos.allKudosPages.calls.get())
    }

    private companion object {
        const val DEDICATED = "#Dedicated"
    }
}
