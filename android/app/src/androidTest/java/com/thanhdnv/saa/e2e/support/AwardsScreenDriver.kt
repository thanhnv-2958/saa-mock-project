package com.thanhdnv.saa.e2e.support

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import com.thanhdnv.saa.R

/**
 * The Awards tab and its entry points from Home, as a user reaches them: the bottom tab, the award menu (a popup root,
 * looked up across all roots like the language menu), Home's ABOUT AWARD, a card's "Chi tiết" and the swipe of Home's
 * award row. Copy comes from the app's resources in the language [SaaScreens] expects.
 */
class AwardsScreenDriver(private val compose: ComposeTestRule, private val screens: SaaScreens) {

    fun isAwardsShown(): Boolean = screens.isTextShown(screens.text(R.string.awards_title))

    fun awaitAwards(): Boolean = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { isAwardsShown() }

    /** The bottom bar's Awards tab, by role and label (unmerged, as the Profile tab). */
    fun tapAwardsTab() {
        compose.onNode(screens.bottomTab(screens.text(R.string.tab_awards)), useUnmergedTree = true).performClick()
    }

    /**
     * Opens the award menu from its field, which is described by the award it shows ([selectedName]). The field is drawn
     * only once the awards have loaded (the loading state shows the title and a spinner), so it is awaited before the click.
     */
    fun openSelector(selectedName: String) {
        val description = screens.text(R.string.awards_selector_a11y, screens.language, selectedName)
        val field = hasContentDescription(description) and hasClickAction()
        check(pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { exists(field) }) {
            "the award menu field for $selectedName is not shown (the awards may still be loading)"
        }
        compose.onNode(field).performClick()
    }

    /** Picks [name] from the open menu. */
    fun chooseAward(name: String) {
        compose.onNode(hasText(name) and hasClickAction()).performClick()
    }

    /** Home's ABOUT AWARD: opens Awards on the first award. */
    fun tapAboutAward() {
        compose.onNode(hasText(screens.text(R.string.home_about_award)) and hasClickAction()).performClick()
    }

    /**
     * Brings the card's "Chi tiết" on screen by real page swipes, then one real swipe left over Home's award row. The
     * card must move left by at least [MIN_SWIPE_PX]: a visibility check alone would not prove the swipe.
     */
    fun swipeHomeAwardRowTo(cardName: String) {
        val card = detailButton(cardName)
        scrollHomePageToAwardRow(card)
        compose.waitForIdle()
        val before = compose.onNode(card).fetchSemanticsNode().boundsInRoot.left
        compose.onNode(hasScrollToIndexAction()).performTouchInput {
            swipeLeft(startX = width * 0.7f, endX = width * 0.2f, durationMillis = SWIPE_MS)
        }
        var after = before
        val moved = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) {
            after = compose.onNode(card).fetchSemanticsNode().boundsInRoot.left
            after < before - MIN_SWIPE_PX
        }
        check(moved) { "the Home award row did not move $cardName left (card left $before -> $after px)" }
    }

    /**
     * The award row sits below the first screen of Home. Its nodes report no bounds until the page scrolls them into
     * view (bounds are clipped to the visible area), so the page is swiped up, as a user would, until [card] is on screen.
     */
    private fun scrollHomePageToAwardRow(card: SemanticsMatcher) {
        repeat(MAX_PAGE_SWIPES) {
            if (isDisplayed(card)) return
            screens.scrollHomeDown()
            compose.waitForIdle()
        }
        check(isDisplayed(card)) { "the Home award row is still below the screen after $MAX_PAGE_SWIPES swipes" }
    }

    private fun isDisplayed(matcher: SemanticsMatcher): Boolean =
        runCatching { compose.onNode(matcher).assertIsDisplayed() }.isSuccess

    private fun exists(matcher: SemanticsMatcher): Boolean =
        runCatching { compose.onNode(matcher).assertExists() }.isSuccess

    /** A card's "Chi tiết" (its description names the award); it must be on screen before the tap. */
    fun tapAwardDetail(cardName: String) {
        compose.onNode(detailButton(cardName)).assertIsDisplayed().performClick()
    }

    /** Vertical scroll of the Awards page, 0 at the top. Home is not composed on the Awards tab, so the page is the only vertical container. */
    fun pageScrollPosition(): Float? = screens.homeScrollPosition()

    private fun detailButton(cardName: String): SemanticsMatcher =
        hasContentDescription(screens.text(R.string.home_award_detail_a11y, screens.language, cardName)) and hasClickAction()

    private companion object {
        const val SWIPE_MS = 600L
        const val MIN_SWIPE_PX = 1f
        /** Each page swipe moves Home by about 720 px on the A22; the award row needs about two of them. */
        const val MAX_PAGE_SWIPES = 4
    }
}
