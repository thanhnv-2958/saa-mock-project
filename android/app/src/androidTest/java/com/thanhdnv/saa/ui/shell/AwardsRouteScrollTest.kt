package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.ABOUT_AWARD
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_AWARDS
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_HOME
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A menu pick's scroll to the award picture dies with the Awards route (F004 AC7): leaving the tab while the animation
 * runs must not make it finish on return and override the position the shell kept for the tab.
 */
@RunWith(AndroidJUnit4::class)
class AwardsRouteScrollTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    @Test
    fun aMenuPickInterruptedByATabSwitchDoesNotScrollOnReturn() {
        shell.launch()
        shell.awaitHome()
        shell.openAwardsTab()
        shell.chooseAward("Top Talent", "MVP")
        val pictureScroll = shell.pageScrollValue() // where a finished pick leaves the page
        assertTrue("choosing did not scroll", pictureScroll > 0f)
        // Back to a fresh Awards page: ABOUT AWARD reopens it at the top, MVP still selected.
        shell.tapTab(TAB_HOME)
        shell.awaitHome()
        compose.onNodeWithText(ABOUT_AWARD).performScrollTo().performClick()
        shell.waitForNode(awardHeading("Top Talent"))
        assertEquals(0f, shell.pageScrollValue())
        shell.openAwardMenu("Top Talent")
        shell.waitForNode(menuRow("MVP"))

        compose.mainClock.autoAdvance = false
        compose.onNode(menuRow("MVP")).performSemanticsAction(SemanticsActions.OnClick)
        repeat(FRAMES_INTO_ANIMATION) { compose.mainClock.advanceTimeByFrame() }
        // Semantics action, not a click: a click injected on the test clock moves it 100 ms, a third of the animation.
        shell.tab(TAB_HOME).performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.autoAdvance = true // the route leaves within a frame or two, the rest settles
        shell.awaitHome()
        compose.waitForIdle()
        shell.tapTab(TAB_AWARDS)
        shell.waitForNode(awardHeading("MVP"))
        compose.waitForIdle()

        val returned = shell.pageScrollValue()
        assertTrue("the pending scroll ran on return: $returned (a finished pick: $pictureScroll)", returned < pictureScroll / 2)
    }

    private companion object {
        const val FRAMES_INTO_ANIMATION = 3
    }
}
