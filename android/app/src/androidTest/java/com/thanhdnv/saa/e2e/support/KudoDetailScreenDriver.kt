package com.thanhdnv.saa.e2e.support

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.centerLeft
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import com.thanhdnv.saa.R

/**
 * The Kudo detail (F005 A24..A27) and the ways in and out of it: the Kudos tab's ALL KUDOS "Xem chi tiết" buttons (no test
 * tags, so they are read by position under the section title), the All Kudos card body (`allKudosCard:<id>`), the detail
 * card (`kudoDetailCard`), its image tiles (`kudoDetailImage:<n>`) and the full-screen viewer (`kudoImageViewer`). The viewer
 * is a dialog, so it is read through every root, not through [SaaScreens]' activity-only queries.
 */
class KudoDetailScreenDriver(private val compose: ComposeTestRule, private val screens: SaaScreens) {

    /**
     * Scrolls the tab until the ALL KUDOS "Xem chi tiết" at [index] (0 = the first card of the section) is on screen, and
     * returns the section title's position: the value a test compares after the round trip.
     */
    fun revealAllKudosCardDetail(index: Int): Float {
        compose.onAllNodes(detailButton(), useUnmergedTree = true)[sectionButtonOrdinals()[index]].performScrollTo()
        return allKudosHeadingY()
    }

    /** Taps the ALL KUDOS "Xem chi tiết" at [index], as a user does on the Kudos tab. */
    fun tapAllKudosCardDetail(index: Int) {
        compose.onAllNodes(detailButton(), useUnmergedTree = true)[sectionButtonOrdinals()[index]].performScrollTo().performClick()
    }

    /**
     * The "ALL KUDOS" title's y in the window, or NaN while it is not composed. Unclipped: boundsInRoot would stop at the
     * scroll viewport, so a comparison of it could pass without the list having moved at all.
     */
    fun allKudosHeadingY(): Float = runCatching {
        compose.onNode(allKudosTitle(), useUnmergedTree = true).fetchSemanticsNode().positionInRoot.y
    }.getOrDefault(Float.NaN)

    fun awaitAllKudosHeading(): Boolean = screens.awaitText(screens.text(R.string.kudos_title_all))

    /** A card body on All Kudos: its left padding, where no child takes the tap, so only the card's own click opens it. */
    fun tapAllKudosCardBody(kudosId: String) {
        compose.onNode(hasTestTag(CARD_TAG_PREFIX + kudosId), useUnmergedTree = true)
            .performTouchInput { click(centerLeft + Offset(BODY_TAP_INSET_PX, 0f)) }
    }

    fun awaitDetail(): Boolean = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { isDetailShown() }

    fun isDetailShown(): Boolean = inTree(hasTestTag(DETAIL_CARD_TAG))

    fun awaitDetailGone(): Boolean = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { !isDetailShown() }

    fun awaitTile(position: Int): Boolean = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { isTileShown(position) }

    fun isTileShown(position: Int): Boolean = inTree(hasTestTag(tileTag(position)))

    fun tapTile(position: Int) {
        compose.onNode(hasTestTag(tileTag(position)), useUnmergedTree = true).performScrollTo().performClick()
    }

    fun isViewerShown(): Boolean = inTree(hasTestTag(VIEWER_TAG))

    fun awaitViewerGone(): Boolean = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { !isViewerShown() }

    /** The viewer's page reads "Ảnh n trên m, xem toàn màn hình": true once that page is the one on screen. */
    fun awaitViewerPage(position: Int, count: Int): Boolean = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) {
        inTree(hasContentDescription(screens.text(R.string.a11y_kudo_image_viewer, screens.language, position, count)))
    }

    fun swipeViewerLeft() {
        compose.onNode(hasTestTag(VIEWER_TAG), useUnmergedTree = true).performTouchInput { swipeLeft() }
    }

    /** The top bar's back on the detail (the same bar as All Kudos), brought to a tap as a user taps it. */
    fun tapDetailBack() {
        compose.onNode(hasContentDescription(screens.text(R.string.a11y_all_kudos_back)) and hasClickAction()).performClick()
    }

    /** True when the detail card holds [matcher]: the anonymous label, the alias, a department code. */
    fun isInCard(matcher: SemanticsMatcher): Boolean = inTree(matcher and hasAnyAncestor(hasTestTag(DETAIL_CARD_TAG)))

    /**
     * A department code (e.g. CECV10) on the SENDER's half of the detail card (the left one: the receiver's code sits on the
     * right and is not the sender's). An anonymous sender has none: the alias and the label replace it.
     */
    fun senderDepartmentCodeShown(): Boolean {
        val middle = compose.onNode(hasTestTag(DETAIL_CARD_TAG), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center.x
        return compose.onAllNodes(departmentCodeNode(), useUnmergedTree = true)
            .fetchSemanticsNodes(atLeastOneRootRequired = false)
            .any { it.boundsInRoot.center.x < middle }
    }

    private fun departmentCodeNode(): SemanticsMatcher = SemanticsMatcher("text is a department code") { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.any { DEPARTMENT_CODE.matches(it.text) } == true
    } and hasAnyAncestor(hasTestTag(DETAIL_CARD_TAG))

    fun isLoadingShown(): Boolean = inTree(hasContentDescription(screens.text(R.string.a11y_home_loading)))

    /**
     * The ordinal, among all "Xem chi tiết" buttons of the tab, of each button below the ALL KUDOS title. Tree order is the
     * layout order, and it is not clipped to the viewport (the Highlight's buttons come before the title and are skipped).
     */
    private fun sectionButtonOrdinals(): List<Int> {
        val all = compose.onAllNodes(anyNode, useUnmergedTree = true).fetchSemanticsNodes()
        val title = all.indexOfFirst { allKudosTitle().matches(it) }
        check(title >= 0) { "ALL KUDOS title not composed on the Kudos tab" }
        val buttons = all.filter { detailButton().matches(it) }.map { it.id }
        return all.withIndex()
            .filter { it.index > title && detailButton().matches(it.value) }
            .map { buttons.indexOf(it.value.id) }
    }

    private fun detailButton(): SemanticsMatcher =
        hasContentDescription(screens.text(R.string.a11y_kudos_card_detail, screens.language, ""), substring = true) and hasClickAction()

    private fun allKudosTitle(): SemanticsMatcher = hasText(screens.text(R.string.kudos_title_all))

    private val anyNode = SemanticsMatcher("any node") { true }

    private fun tileTag(position: Int) = "kudoDetailImage:$position"

    /** Roots of every kind: a dialog (the viewer) is not an ancestor-free node of the activity. */
    private fun inTree(matcher: SemanticsMatcher): Boolean =
        compose.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()

    private companion object {
        const val DETAIL_CARD_TAG = "kudoDetailCard"
        const val VIEWER_TAG = "kudoImageViewer"
        const val CARD_TAG_PREFIX = "allKudosCard:"

        /** Inside the card's 11.5 dp left padding (about 30 px at 2.6x): no child is drawn there. */
        const val BODY_TAP_INSET_PX = 8f

        /** A department code as the card shows it (CECV10, CEVC4): a few capitals then digits, nothing else. */
        val DEPARTMENT_CODE = Regex("""[A-Z]{2,5}\d{1,3}""")
    }
}
