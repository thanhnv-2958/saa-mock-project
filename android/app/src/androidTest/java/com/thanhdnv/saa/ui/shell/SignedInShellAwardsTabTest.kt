package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.ABOUT_AWARD
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_AWARDS
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_HOME
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_PROFILE
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Awards tab in the shell (F001 DEC-008..010, F003 FR-218, F004 A5-A12): its entry points, Back, the award menu, and
 * the selection and scroll it keeps across tab switches. Awards loads on its first open only; Home never reloads for it.
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellAwardsTabTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    private fun comingSoon() = shell.text(R.string.home_coming_soon_snackbar)

    @Test
    fun awardsTabShowsTheFirstAwardWithoutTheFabLoadsOnceAndBackReturnsHome() {
        shell.launch()
        shell.awaitHome()

        shell.openAwardsTab()

        shell.tab(TAB_AWARDS).assertIsSelected()
        compose.onNodeWithContentDescription(shell.text(R.string.a11y_home_fab_pen)).assertDoesNotExist()
        compose.onNodeWithText(ABOUT_AWARD).assertDoesNotExist()
        assertEquals(1, shell.awardsScreen.calls.get())

        DialogSystemInput.pressBack()

        shell.awaitHome()
        shell.tab(TAB_HOME).assertIsSelected()
        assertEquals(Lifecycle.State.RESUMED, compose.activityRule.scenario.state)
        assertEquals(1, shell.events.calls.get())
        assertEquals(1, shell.awards.calls.get())
    }

    @Test
    fun theAwardsTabOnAwardsDoesNothing() {
        shell.launch()
        shell.awaitHome()
        shell.openAwardsTab()
        shell.chooseAward("Top Talent", "MVP")
        val scrolled = shell.pageScrollValue()

        shell.tapTab(TAB_AWARDS)
        compose.waitForIdle()

        assertEquals(0, shell.count(hasText(comingSoon())))
        assertEquals(scrolled, shell.pageScrollValue())
        compose.onNode(awardHeading("MVP")).assertExists()
        assertEquals(1, shell.awardsScreen.calls.get())
    }

    @Test
    fun tabSwitchesKeepTheChosenAwardAndItsScrollWithoutReloadingEitherTab() {
        shell.launch()
        shell.awaitHome()
        shell.openAwardsTab()
        shell.chooseAward("Top Talent", "MVP")
        val scrolled = shell.pageScrollValue()
        assertTrue("choosing did not scroll", scrolled > 0f)

        shell.tapTab(TAB_HOME)
        shell.awaitHome()
        shell.tapTab(TAB_PROFILE)
        shell.waitForNode(hasText(shell.text(R.string.home_logout)) and hasClickAction())
        shell.tapTab(TAB_AWARDS)
        shell.waitForNode(awardHeading("MVP"))

        assertEquals(scrolled, shell.pageScrollValue())
        assertEquals(1, shell.awardsScreen.calls.get())
        assertEquals(1, shell.events.calls.get())
        assertEquals(1, shell.awards.calls.get())
    }

    @Test
    fun aboutAwardOpensTheFirstAwardAtTheTopAfterAnotherWasChosen() {
        shell.launch()
        shell.awaitHome()
        shell.openAwardsTab()
        shell.chooseAward("Top Talent", "MVP")
        shell.tapTab(TAB_HOME)
        shell.awaitHome()

        compose.onNodeWithText(ABOUT_AWARD).performScrollTo().performClick()

        shell.waitForNode(awardHeading("Top Talent"))
        shell.tab(TAB_AWARDS).assertIsSelected()
        assertEquals(0f, shell.pageScrollValue())
        assertEquals(0, shell.count(hasText(comingSoon())))
        assertEquals(1, shell.awardsScreen.calls.get())
    }

    @Test
    fun cardDetailOpensThatAwardAtTheTopBeforeAndAfterAwardsLoaded() {
        shell.awards.result = LoadResult.Success(shellTestAwardsWithTopProject)
        shell.awardsScreen.result = LoadResult.Success(shellTestAwardsWithTopProject)
        val awardsData = CompletableDeferred<Unit>().also { shell.awardsScreenGate = it }
        shell.launch()
        shell.waitForNode(hasText("Top Project"))
        val cardDetail = compose.onNodeWithContentDescription(shell.text(R.string.home_award_detail_a11y, "Top Project"))
        // The card row first: scrolling to the button itself would only scroll the row, not the Home column.
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange)).performScrollTo()

        cardDetail.performClick()

        shell.waitForNode(hasContentDescription(shell.text(R.string.a11y_home_loading))) // Awards has no data yet
        shell.tab(TAB_AWARDS).assertIsSelected()
        awardsData.complete(Unit)
        shell.waitForNode(awardHeading("Top Project"))
        assertEquals(0f, shell.pageScrollValue())

        shell.chooseAward("Top Project", "MVP")
        shell.tapTab(TAB_HOME)
        shell.waitForNode(hasText("Top Project")) // Home kept its scroll: the card row is still in view
        cardDetail.performClick()

        shell.waitForNode(awardHeading("Top Project"))
        assertEquals(0f, shell.pageScrollValue())
        assertEquals(1, shell.awardsScreen.calls.get())
    }

    @Test
    fun choosingFromTheMenuScrollsThePictureJustBelowTheHeader() {
        shell.launch()
        shell.awaitHome()
        shell.openAwardsTab()
        assertEquals(0f, shell.pageScrollValue())

        shell.chooseAward("Top Talent", "MVP")

        // AwardDetailContent: the 160 picture, 16 below it the 24 name row, the name centred in it (2 from its top).
        val pictureTop = compose.onNode(awardHeading("MVP")).getUnclippedBoundsInRoot().top - 178.dp
        val headerBottom = shell.headerBottom()
        assertTrue("the page did not scroll", shell.pageScrollValue() > 0f)
        assertTrue("picture top $pictureTop under the header (bottom $headerBottom)", pictureTop >= headerBottom - 1.dp)
        assertTrue("picture top $pictureTop not brought up (header bottom $headerBottom)", pictureTop <= headerBottom + 48.dp)
    }

    @Test
    fun backWithTheMenuOpenClosesOnlyTheMenu() {
        shell.launch()
        shell.awaitHome()
        shell.openAwardsTab()
        shell.openAwardMenu("Top Talent")
        shell.waitForNode(menuRow("MVP"))

        DialogSystemInput.pressBack()

        shell.waitFor { shell.count(menuRow("MVP")) == 0 }
        shell.tab(TAB_AWARDS).assertIsSelected()
        compose.onNode(awardHeading("Top Talent")).assertExists()
    }

    @Test
    fun kudosDetailOnAwardsOpensKudosAtTheTopWithoutAToast() {
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.scrollKudosDown()
        shell.openAwardsTab()

        compose.onNode(hasText(shell.text(R.string.home_kudos_detail)) and hasClickAction()).performScrollTo().performClick()

        shell.waitForNode(kudosLoaded)
        shell.tab(SignedInShellTestHarness.TAB_KUDOS).assertIsSelected()
        assertEquals(0f, shell.pageScrollValue())
        assertEquals(0, shell.count(hasText(comingSoon())))
    }
}
