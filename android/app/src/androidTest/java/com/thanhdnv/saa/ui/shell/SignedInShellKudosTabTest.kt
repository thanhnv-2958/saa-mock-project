package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_HOME
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_KUDOS
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Kudos tab in the shell (F001 A6, DEC-010, FR-112..FR-115; F003 A9; F005 A1, A14): it loads its five blocks on its
 * first open only and never shows the FAB; tab switches keep its filter, carousel page and scroll; the Home entry points
 * open it at the top with the filter kept; Back goes to Home, a re-tap does nothing, and Back with a menu open closes
 * only the menu. No entry point to Kudos shows "Sắp ra mắt" any more.
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellKudosTabTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    private fun comingSoon() = shell.text(R.string.home_coming_soon_snackbar)

    private fun tapDescribed(@StringRes description: Int) =
        compose.onNodeWithContentDescription(shell.text(description)).performClick()

    /** Home's Kudos "Chi tiết": the award cards' "Chi tiết" carry a content description, this one does not. */
    private fun homeKudosDetail() = hasText(shell.text(R.string.home_kudos_detail)) and hasClickAction() and
        SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription)

    private val dedicated = "#Dedicated"

    @Test
    fun theKudosTabLoadsEveryBlockOnceWithoutTheFabOrAToastAndBackReturnsHome() {
        shell.launch()
        shell.awaitHome()

        shell.openKudosTab()

        shell.tab(TAB_KUDOS).assertIsSelected()
        compose.onNodeWithText(shell.text(R.string.kudos_title_highlight)).assertExists()
        compose.onNodeWithContentDescription(shell.text(R.string.a11y_home_fab_pen)).assertDoesNotExist()
        assertEquals(0, shell.count(hasText(comingSoon())))
        assertEquals(KUDOS_OPEN_READS, shell.kudos.calls.get())

        DialogSystemInput.pressBack()

        shell.awaitHome()
        shell.tab(TAB_HOME).assertIsSelected()
        assertEquals(Lifecycle.State.RESUMED, compose.activityRule.scenario.state)
        assertEquals(1, shell.events.calls.get())
        assertEquals(KUDOS_OPEN_READS, shell.kudos.calls.get())
    }

    @Test
    fun tabSwitchesAndAReTapKeepTheFilterPageAndScrollWithoutReloadingAnyTab() {
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.pickKudosFilter(R.string.kudos_filter_hashtag, shell.text(R.string.kudos_filter_hashtag), dedicated)
        shell.waitForNode(hasText("1/3")) // Kudos 1, 3 and 5 carry #Dedicated
        tapDescribed(R.string.a11y_kudos_next_page)
        shell.waitForNode(hasText("2/3"))
        shell.scrollKudosDown()
        val scrolled = shell.pageScrollValue()
        val reads = shell.kudos.calls.get()

        shell.tapTab(TAB_KUDOS)
        compose.waitForIdle()
        assertEquals(0, shell.count(hasText(comingSoon())))
        assertEquals(scrolled, shell.pageScrollValue())

        shell.tapTab(TAB_HOME)
        shell.awaitHome()
        shell.openAwardsTab()
        shell.tapTab(TAB_KUDOS)
        shell.waitForNode(shell.kudosFilter(R.string.kudos_filter_hashtag, dedicated))

        compose.onNodeWithText("2/3").assertExists()
        assertEquals(scrolled, shell.pageScrollValue())
        assertEquals(reads, shell.kudos.calls.get())
        assertEquals(1, shell.events.calls.get())
        assertEquals(1, shell.awardsScreen.calls.get())
    }

    @Test
    fun everyKudosEntryOnHomeOpensKudosAtTheTopWithTheFilterKept() {
        val entries = listOf<Pair<String, () -> Unit>>(
            "FAB S" to { tapDescribed(R.string.a11y_home_fab_kudos) },
            "ABOUT KUDOS" to { compose.onNodeWithText("ABOUT KUDOS").performScrollTo().performClick() },
            "Kudos detail" to { compose.onNode(homeKudosDetail()).performScrollTo().performClick() },
        )
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.pickKudosFilter(R.string.kudos_filter_department, shell.text(R.string.kudos_filter_department), "CEVC1")
        val reads = shell.kudos.calls.get()

        for ((entry, tap) in entries) {
            shell.scrollKudosDown()
            shell.tapTab(TAB_HOME)
            shell.awaitHome()

            tap()

            shell.waitForNode(shell.kudosFilter(R.string.kudos_filter_department, "CEVC1"))
            shell.tab(TAB_KUDOS).assertIsSelected()
            assertEquals("$entry did not open Kudos at the top", 0f, shell.pageScrollValue())
            assertEquals("$entry showed a toast", 0, shell.count(hasText(comingSoon())))
        }
        assertEquals(reads, shell.kudos.calls.get())
    }

    @Test
    fun backWithAFilterMenuOpenClosesOnlyTheMenu() {
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        val hashtag = shell.text(R.string.kudos_filter_hashtag)
        compose.onNode(shell.kudosFilter(R.string.kudos_filter_hashtag, hashtag)).performClick()
        shell.waitForNode(kudosMenuRow(dedicated))

        DialogSystemInput.pressBack()

        shell.waitFor { shell.count(kudosMenuRow(dedicated)) == 0 }
        shell.tab(TAB_KUDOS).assertIsSelected()
        compose.onNode(shell.kudosFilter(R.string.kudos_filter_hashtag, hashtag)).assertExists()
        compose.onNode(hasContentDescription(shell.text(R.string.a11y_home_fab_pen))).assertDoesNotExist()
        assertEquals(KUDOS_OPEN_READS, shell.kudos.calls.get())
    }
}
