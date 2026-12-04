package com.thanhdnv.saa.ui.shell

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.awards.AwardPrize
import com.thanhdnv.saa.awards.AwardRecord
import com.thanhdnv.saa.content.LocalizedText

/** [shellTestAwards] with "Top Project" second, for the hand-over from Home card 2 (Home and Awards read the same list). */
internal val shellTestAwardsWithTopProject: List<AwardRecord> = listOf(
    shellTestAwards.first(),
    AwardRecord(
        id = "award-top-project",
        imageKey = "top_project",
        name = LocalizedText("Top Project", null, null),
        description = LocalizedText("Mô tả Top Project", null, null),
        quantity = 2,
        quantityUnit = LocalizedText("Tập thể", null, null),
        prizes = listOf(AwardPrize(15_000_000L, LocalizedText("cho mỗi giải thưởng", null, null))),
    ),
) + shellTestAwards.drop(1)

internal fun SignedInShellTestHarness.tab(label: String) = compose.onNode(hasText(label) and hasClickAction())

/** Opens the Awards tab from another tab and waits for its first award (the fixtures' "Top Talent"). */
internal fun SignedInShellTestHarness.openAwardsTab() {
    tapTab(SignedInShellTestHarness.TAB_AWARDS)
    waitForNode(awardHeading("Top Talent"))
}

/** The selected award's name: the heading of the detail block (the menu field reads the same text, not as a heading). */
internal fun awardHeading(name: String): SemanticsMatcher = isHeading() and hasText(name)

/** The one vertical scroll of the tab on screen (Home or Awards). */
internal val pageScroll = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)

internal fun SignedInShellTestHarness.pageScrollValue(): Float =
    compose.onNode(pageScroll).fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()

/** Bottom of the pinned header: ShellHeader is status bar + 60 high and draws its logo 8 below the status bar. */
internal fun SignedInShellTestHarness.headerBottom(): Dp =
    compose.onNodeWithContentDescription(text(R.string.a11y_app_logo)).getUnclippedBoundsInRoot().top + 52.dp

/** The award menu, opened from its field, which shows [current]. */
internal fun SignedInShellTestHarness.openAwardMenu(current: String) =
    compose.onNodeWithContentDescription(text(R.string.awards_selector_a11y, current)).performClick()

internal fun menuRow(name: String): SemanticsMatcher = hasText(name) and hasClickAction() and hasAnyAncestor(isPopup())

/** Picks [target] in the award menu and waits until the detail shows it. */
internal fun SignedInShellTestHarness.chooseAward(current: String, target: String) {
    openAwardMenu(current)
    compose.onNode(menuRow(target)).performClick()
    waitForNode(awardHeading(target))
    compose.waitForIdle() // the scroll to the picture has finished
}
