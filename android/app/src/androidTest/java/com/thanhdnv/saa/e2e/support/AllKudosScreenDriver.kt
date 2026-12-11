package com.thanhdnv.saa.e2e.support

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import com.thanhdnv.saa.R

/**
 * The All Kudos screen (F005 A22) as a user drives it from the Kudos tab: the "View all Kudos" entry, the card list read
 * through its test tags (`allKudosList`, `allKudosCard:<id>`), the top-bar back and the bottom bar's Kudos tab. Cards are
 * composed only near the viewport, so [walkLoadedCards] scrolls card by card to read every card loaded so far.
 */
class AllKudosScreenDriver(private val compose: ComposeTestRule, private val screens: SaaScreens) {

    /** The Kudos tab's "View all Kudos", brought on screen first: it sits below the fold of the tab. */
    fun tapViewAllKudos() {
        compose.onNode(viewAllButton()).performScrollTo().performClick()
    }

    fun awaitViewAllKudosDisplayed(): Boolean = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { isViewAllKudosDisplayed() }

    /** "View all Kudos" is on screen (not merely composed): what a user sees after the tab was scrolled back. */
    fun isViewAllKudosDisplayed(): Boolean = runCatching {
        compose.onNode(viewAllButton()).assertIsDisplayed()
    }.isSuccess

    /** The All Kudos title and its card list are both on screen. */
    fun awaitOpen(): Boolean = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) {
        screens.isTextShown(screens.text(R.string.kudos_all_screen_title)) && isListShown()
    }

    fun isListShown(): Boolean = inActivity(hasTestTag(LIST_TAG))

    /** The shell header (its logo) is not drawn over All Kudos. */
    fun isShellHeaderShown(): Boolean = inActivity(hasContentDescription(screens.text(R.string.a11y_app_logo)))

    /** The bottom bar's Kudos tab is the selected one. */
    fun isKudosTabSelected(): Boolean = compose.onAllNodes(
        screens.bottomTab(screens.text(R.string.tab_kudos)) and SemanticsMatcher.expectValue(SemanticsProperties.Selected, true),
        useUnmergedTree = true,
    ).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()

    /** The top bar's back, as a user taps it. */
    fun tapBack() {
        compose.onNode(hasContentDescription(screens.text(R.string.a11y_all_kudos_back)) and hasClickAction()).performClick()
    }

    /** The id of the first card on screen: null while the list shows no card. */
    fun firstCardId(): String? = visibleCardIds().firstOrNull()

    /**
     * Adds to [seen] the id of every card loaded so far, walking the list from its top one card at a time. A jump to a
     * far index would skip the cards in between, so each step moves by one card.
     */
    fun walkLoadedCards(seen: MutableSet<String>) {
        check(pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { seen += visibleCardIds(); seen.isNotEmpty() }) {
            "no card shown on All Kudos"
        }
        var index = 0
        while (index < seen.size) {
            scrollToCard(index)
            seen += visibleCardIds()
            index++
        }
    }

    /**
     * Scrolls to the end of the loaded cards until [target] distinct ids are seen. Each round the last card goes to the
     * bottom, which asks the ViewModel for the next page; the round fails when no card arrives within [PAGE_TIMEOUT_MS].
     */
    fun loadUntil(seen: MutableSet<String>, target: Int) {
        walkLoadedCards(seen)
        while (seen.size < target) {
            val before = seen.size
            val grew = pollUntil(PAGE_TIMEOUT_MS) {
                scrollToCard(before - 1)
                seen += visibleCardIds()
                seen.size > before
            }
            check(grew) { "no card added after $before (spinner shown: ${isLoadingMoreShown()})" }
            walkLoadedCards(seen)
        }
    }

    /** Scrolls the list so that the card at [index] (counted from the first) is at its top. */
    private fun scrollToCard(index: Int) {
        compose.onNode(hasTestTag(LIST_TAG) and hasScrollToIndexAction()).performScrollToIndex(index)
    }

    private fun isLoadingMoreShown(): Boolean = inActivity(hasTestTag(LOADING_MORE_TAG))

    /** Card ids composed now, in list order. Only the cards near the viewport are composed. */
    private fun visibleCardIds(): List<String> = compose.onAllNodes(cardTag(), useUnmergedTree = true)
        .fetchSemanticsNodes(atLeastOneRootRequired = false)
        .mapNotNull { it.config.getOrNull(SemanticsProperties.TestTag)?.removePrefix(CARD_TAG_PREFIX) }

    private fun cardTag() = SemanticsMatcher("All Kudos card tag") { node ->
        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(CARD_TAG_PREFIX) == true
    }

    private fun viewAllButton() = hasText(screens.text(R.string.kudos_view_all)) and hasClickAction()

    private fun inActivity(matcher: SemanticsMatcher): Boolean =
        compose.onAllNodes(matcher and !hasAnyAncestor(isDialog())).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()

    private companion object {
        const val LIST_TAG = "allKudosList"
        const val LOADING_MORE_TAG = "allKudosLoadingMore"
        const val CARD_TAG_PREFIX = "allKudosCard:"

        /** A page is one round trip to the local stack; a stalled one is retried by the client for about 47 s (debugger). */
        const val PAGE_TIMEOUT_MS = 30_000L
    }
}
