package com.thanhdnv.saa.ui.shell

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.thanhdnv.saa.R
import org.junit.Assert.assertEquals

/** The Kudo detail's frozen test hooks (integration contract § 1). */
internal val kudoDetailCard = hasTestTag("kudoDetailCard")
internal val kudoDetailScroll = hasTestTag("kudoDetailScroll")
internal val kudoDetailNotFound = hasTestTag("kudoDetailNotFound")

/** [content] as drawn inside the detail card. */
internal fun detailText(content: String): SemanticsMatcher = hasText(content) and hasAnyAncestor(kudoDetailCard)

/** The detail's pinned top-bar title ("Kudo", the same in every language). */
internal val detailTitle = hasText("Kudo")

internal fun SignedInShellTestHarness.detailScrollValue(): Float =
    compose.onNode(kudoDetailScroll).fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()

/**
 * "Xem chi tiết" of the card of the Kudos received by [receiver]: the last match, which is the ALL KUDOS list of the Kudos
 * tab (Highlight sits above it) or the one card of All Kudos. Scrolled into view first.
 */
internal fun SignedInShellTestHarness.tapCardDetail(receiver: String) {
    compose.onAllNodes(detailButton(receiver)).onLast().performScrollTo().performClick()
}

/** The "Xem chi tiết" button of the cards of the Kudos received by [receiver], by its spoken label. */
internal fun SignedInShellTestHarness.detailButton(receiver: String): SemanticsMatcher =
    hasContentDescription(text(R.string.a11y_kudos_card_detail, receiver)) and hasClickAction()

/** The detail of [id] is up: one read of it was asked, the card shows, the shell header is gone, Kudos stays selected. */
internal fun SignedInShellTestHarness.awaitDetail(id: String, content: String) {
    waitForNode(detailText(content))
    assertEquals(id, kudos.detailIds.last())
    compose.onNode(shellHeader()).assertDoesNotExist()
    compose.onNode(detailTitle).assertExists()
}

/** Opens the Kudos tab and from it the detail of Kudos [n] (ALL KUDOS list), waiting for its card. */
internal fun SignedInShellTestHarness.openDetailFromTheTab(n: Int) {
    awaitHome()
    openKudosTab()
    tapCardDetail("Người nhận $n")
    awaitDetail("kudos-$n", "Lời cảm ơn số $n")
}

/** Opens the Kudos tab, All Kudos and from it the detail of the card [cardId] (its text is [content]). */
internal fun SignedInShellTestHarness.openDetailFromAllKudos(cardId: String, content: String) {
    awaitHome()
    openKudosTab()
    openAllKudos()
    waitForNode(allKudosCard(cardId))
    compose.onNode(allKudosCard(cardId)).performClick()
    awaitDetail(cardId, content)
}
