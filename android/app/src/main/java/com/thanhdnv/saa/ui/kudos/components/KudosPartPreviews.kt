package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp


private val Loading = KudosBlockUi.Loading
private val BlankHint = KudosBlockUi.Blank(showReloadHint = true)
private val BlankPlain = KudosBlockUi.Blank(showReloadHint = false)

/** Highlight + Spotlight + All Kudos in one state each, to see every block's own area. */
private fun allBlocks(state: KudosBlockUi<Nothing>) = PreviewScreen.copy(highlight = state, spotlight = state, stats = state, allKudos = state)

@Preview(name = "Every block - Loading", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun LoadingPreview() = KudosPage(allBlocks(Loading))

@Preview(name = "Every block - Blank", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun BlankPreview() = KudosPage(allBlocks(BlankPlain))

@Preview(name = "Every block - Blank + hint", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun BlankHintPreview() = KudosPage(allBlocks(BlankHint))

@Preview(name = "Highlight + All Kudos empty", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun EmptyPreview() = KudosPage(
    PreviewScreen.copy(
        highlight = KudosBlockUi.Content(HighlightUi(emptyList(), 0)),
        allKudos = KudosBlockUi.Content(emptyList()),
    ),
)

@Preview(name = "Empty Spotlight + stats without x2 + no gifts", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun EmptyDetailsPreview() = KudosPage(
    PreviewScreen.copy(
        spotlight = KudosBlockUi.Content(SpotlightUi(0, emptyList(), null)),
        stats = KudosBlockUi.Content(PreviewStats.copy(showDoubleBadge = false, kudosReceived = 0, kudosSent = 0, heartsReceived = 0, gifts = emptyList())),
    ),
    scrollPx = 1500,
)

@Preview(name = "Stats without x2 / with x2 + gifts empty", widthDp = DESIGN_W, heightDp = 700)
@Composable
private fun StatsPreview() = KudosPage {
    Column {
        KudosAllSection(
            KudosBlockUi.Content(PreviewStats.copy(showDoubleBadge = false, gifts = emptyList())),
            Loading,
            PreviewActions,
        )
        Spacer(Modifier.height(16.dp))
        KudosAllSection(KudosBlockUi.Content(PreviewStats), BlankHint, PreviewActions)
    }
}

@Preview(name = "Heart states", widthDp = DESIGN_W, heightDp = 420)
@Composable
private fun HeartStatesPreview() = KudosPage {
    Column {
        KudosCard(PreviewCard.copy(heart = KudosHeartUi(1000, hearted = false, pending = false, enabled = true)), {}, {}, {}, {}, {})
        Spacer(Modifier.height(8.dp))
        KudosCard(PreviewCard.copy(heart = KudosHeartUi(1000, hearted = true, pending = false, enabled = true)), {}, {}, {}, {}, {})
        Spacer(Modifier.height(8.dp))
        KudosCard(PreviewCard.copy(heart = KudosHeartUi(1000, hearted = false, pending = true, enabled = true)), {}, {}, {}, {}, {})
        Spacer(Modifier.height(8.dp))
        KudosCard(PreviewCard.copy(heart = KudosHeartUi(1000, hearted = false, pending = false, enabled = false)), {}, {}, {}, {}, {})
    }
}

@Preview(name = "Card without title badge / hashtags", widthDp = DESIGN_W, heightDp = 420)
@Composable
private fun CardPlainPreview() = KudosPage {
    Column {
        KudosCard(PreviewCardNoExtras, {}, {}, {}, {}, {})
        Spacer(Modifier.height(8.dp))
        KudosCard(PreviewCard, {}, {}, {}, {}, {})
    }
}
