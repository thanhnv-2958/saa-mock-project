package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.ABOUT_AWARD
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_AWARDS
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_HOME
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_KUDOS
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The one "Sắp ra mắt" snackbar for every destination not built yet: never stacked, text fixed at tap time. */
@RunWith(AndroidJUnit4::class)
class ComingSoonSnackbarTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    private val awardCardRow = SemanticsMatcher.keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange)

    private fun comingSoon() = shell.text(R.string.home_coming_soon_snackbar)

    private fun tapDescribed(@StringRes description: Int) =
        compose.onNodeWithContentDescription(shell.text(description)).performClick()

    @Test
    fun threeQuickTapsOnTheAwardsTabShowOneSnackbar() {
        shell.launch()
        shell.awaitHome()

        // One injection: the three taps land before any snackbar coroutine runs, so only a synchronous flag holds.
        compose.onNode(hasText(TAB_AWARDS) and hasClickAction()).performTouchInput { repeat(3) { click() } }

        shell.waitFor { shell.count(hasText(comingSoon())) == 1 }
        shell.letSnackbarTimeOut(comingSoon())
    }

    @Test
    fun everyUnbuiltDestinationShowsComingSoonAndStaysOnHome() {
        shell.launch()
        shell.waitForNode(hasText("Top Talent"))
        val kudosDetail = hasText(shell.text(R.string.home_kudos_detail)) and hasClickAction() and
            SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription) // award "Chi tiết" carry one
        val taps: List<Pair<String, () -> Unit>> = listOf(
            "search" to { tapDescribed(R.string.a11y_home_search) },
            // 6dp above the 32dp bell: inside the 48dp touch target Compose grants small clickables.
            "bell" to {
                compose.onNodeWithContentDescription(shell.text(R.string.a11y_home_notifications))
                    .performTouchInput { click(Offset(centerX, -6.dp.toPx())) }
            },
            "ABOUT AWARD" to { compose.onNodeWithText(ABOUT_AWARD).performScrollTo().performClick() },
            "ABOUT KUDOS" to { compose.onNodeWithText("ABOUT KUDOS").performScrollTo().performClick() },
            "award detail" to {
                // The card row first: scrolling to the button itself would only scroll the row, not the Home column.
                compose.onNode(awardCardRow).performScrollTo()
                compose.onNodeWithContentDescription(shell.text(R.string.home_award_detail_a11y, "Top Talent"))
                    .performClick()
            },
            "Kudos detail" to { compose.onNode(kudosDetail).performScrollTo().performClick() },
            "FAB pen" to { tapDescribed(R.string.a11y_home_fab_pen) },
            "FAB Kudos" to { tapDescribed(R.string.a11y_home_fab_kudos) },
            "Kudos tab" to { shell.tapTab(TAB_KUDOS) },
        )

        shell.tapTab(TAB_HOME) // the selected tab: does nothing
        compose.waitForIdle()
        assertEquals("SAA 2025 on Home", 0, shell.count(hasText(comingSoon())))

        for ((target, tap) in taps) {
            tap()
            runCatching { shell.waitFor { shell.count(hasText(comingSoon())) == 1 } }
                .onFailure { throw AssertionError("$target did not show the snackbar", it) }
            shell.letSnackbarTimeOut(comingSoon())
            compose.onNode(hasText(TAB_HOME) and hasClickAction()).assertIsSelected()
            assertEquals("$target reloaded Home", 1, shell.events.calls.get())
        }
    }

    @Test
    fun languageSwitchWhileShownKeepsTheTextAndTheNextTapUsesTheNewLanguage() {
        shell.launch()
        shell.awaitHome()
        val vietnamese = comingSoon()
        compose.onNode(hasText(TAB_AWARDS) and hasClickAction()).performClick()
        shell.waitForNode(hasText(vietnamese))

        shell.selectLanguage(AppLanguage.JA)
        val japanese = comingSoon()
        shell.waitForNode(hasText(shell.text(R.string.home_awards_title))) // Home is in Japanese now

        compose.onNodeWithText(vietnamese).assertIsDisplayed()
        assertEquals(0, shell.count(hasText(japanese)))

        shell.letSnackbarTimeOut(vietnamese)
        compose.onNode(hasText(TAB_AWARDS) and hasClickAction()).performClick()
        shell.waitForNode(hasText(japanese))
    }
}
