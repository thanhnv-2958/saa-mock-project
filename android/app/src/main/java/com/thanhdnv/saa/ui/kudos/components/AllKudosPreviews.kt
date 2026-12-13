package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.ui.theme.SaaTheme

private val FigmaCards = List(4) { PreviewCard.copy(id = "all$it") } // the design lists 4 identical cards (6891:16171/16172/16173/16578)
private val PreviewAllKudosActions = AllKudosActions({}, {}, { _ -> }, { _ -> }, {}, { _ -> })

private fun content(cards: List<KudosCardUi> = FigmaCards, loadingMore: Boolean = false, refreshing: Boolean = false) =
    AllKudosScreenUi(KudosBlockUi.Content(AllKudosPageUi(cards, loadingMore)), refreshing)

/** The screen at the design width; 44 stands in for the iOS status bar, as in the Kudos tab previews. */
@Composable
private fun AllKudosPage(ui: AllKudosScreenUi = content(), firstItem: Int = 0) = SaaTheme {
    AllKudosScreenContent(ui, rememberLazyListState(initialFirstVisibleItemIndex = firstItem), PreviewAllKudosActions, 44.dp)
}

@Preview(name = "Content (4 Figma cards)", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun ContentPreview() = AllKudosPage()

@Preview(name = "Scrolled (top bar and title pinned)", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun ScrolledPreview() = AllKudosPage(content(PreviewCards + FigmaCards), firstItem = 2)

@Preview(name = "Loading more", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun LoadingMorePreview() = AllKudosPage(content(loadingMore = true), firstItem = 3)

@Preview(name = "End of list (no spinner)", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun EndPreview() = AllKudosPage(content(), firstItem = 3)

@Preview(name = "Heart states (hearted, pending, own)", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun HeartStatesPreview() = AllKudosPage(content(PreviewCards))

@Preview(name = "Loading first page", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun LoadingPreview() = AllKudosPage(AllKudosScreenUi(KudosBlockUi.Loading, isRefreshing = false))

@Preview(name = "Empty", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun EmptyPreview() = AllKudosPage(content(emptyList()))

@Preview(name = "Blank, no hint", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun BlankPreview() = AllKudosPage(AllKudosScreenUi(KudosBlockUi.Blank(showReloadHint = false), isRefreshing = false))

@Preview(name = "Blank, reload hint", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun BlankHintPreview() = AllKudosPage(AllKudosScreenUi(KudosBlockUi.Blank(showReloadHint = true), isRefreshing = false))

@Preview(name = "Refreshing", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun RefreshingPreview() = AllKudosPage(content(refreshing = true))

@Preview(name = "EN", widthDp = DESIGN_W, heightDp = DESIGN_H, locale = "en")
@Composable
private fun EnglishPreview() = AllKudosPage()

@Preview(name = "JA", widthDp = DESIGN_W, heightDp = DESIGN_H, locale = "ja")
@Composable
private fun JapanesePreview() = AllKudosPage()

@Preview(name = "Font scale 1.3", widthDp = DESIGN_W, heightDp = DESIGN_H, fontScale = 1.3f)
@Composable
private fun LargeFontPreview() = AllKudosPage()
