package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.home.components.ShellHeader
import com.thanhdnv.saa.ui.theme.SaaTheme

internal const val DESIGN_W = 375
internal const val DESIGN_H = 812
private const val BOTTOM_SCROLL_PX = 20000 // clamped to the end of the content

/** The body at the design width under the header and the key-visual, as the screen draws it. 44 stands in for the iOS status bar. */
@Composable
internal fun KudosPage(
    ui: KudosScreenUi = PreviewScreen,
    transform: SpotlightTransformUi = PreviewNoTransform,
    scrollPx: Int = 0,
    language: AppLanguage = AppLanguage.VN,
    content: (@Composable () -> Unit)? = null,
) = SaaTheme {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.fillMaxSize().verticalScroll(ScrollState(scrollPx))) {
            KudosBackground(Modifier.align(Alignment.TopStart))
            Column {
                Spacer(Modifier.height(44.dp))
                ShellHeader(language, {}, {}, {}, hasUnread = true)
                Spacer(Modifier.height(40.dp))
                if (content != null) content() else KudosBody(ui, transform, PreviewActions)
            }
        }
    }
}

@Preview(name = "Full page - top (VN)", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun TopPreview() = KudosPage()

@Preview(name = "Full page - Spotlight", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun SpotlightScrollPreview() = KudosPage(scrollPx = 1500)

@Preview(name = "Full page - bottom (stats, gifts, list)", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun BottomPreview() = KudosPage(scrollPx = BOTTOM_SCROLL_PX)

@Preview(name = "Highlight page 1 of 5", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun HighlightFirstPreview() = KudosPage(PreviewScreen.copy(highlight = KudosBlockUi.Content(HighlightUi(PreviewCards, 0))))

@Preview(name = "Highlight page 5 of 5", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun HighlightLastPreview() = KudosPage(PreviewScreen.copy(highlight = KudosBlockUi.Content(HighlightUi(PreviewCards, 4))))

@Preview(name = "Highlight - filter selected", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun FilterSelectedPreview() = KudosPage(
    PreviewScreen.copy(filters = PreviewFilters.copy(selectedHashtagId = "h1", selectedDepartment = "CECV10")),
)

@Preview(name = "Hashtag menu open", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun HashtagMenuPreview() = KudosPage {
    KudosHighlightBlock(
        PreviewScreen.highlight,
        PreviewFilters.copy(selectedHashtagId = "h1"),
        PreviewActions,
        menuInitiallyExpanded = 1,
    )
}

@Preview(name = "Department menu open", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun DepartmentMenuPreview() = KudosPage {
    KudosHighlightBlock(
        PreviewScreen.highlight,
        PreviewFilters.copy(selectedDepartment = "CEV1"),
        PreviewActions,
        menuInitiallyExpanded = 2,
    )
}

@Preview(name = "Spotlight - zoomed", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun SpotlightZoomedPreview() = KudosPage(transform = PreviewZoomed, scrollPx = 1500)

@Preview(name = "Full page - EN", widthDp = DESIGN_W, heightDp = DESIGN_H, locale = "en")
@Composable
private fun EnglishPreview() = KudosPage(language = AppLanguage.EN)

@Preview(name = "Full page - JA", widthDp = DESIGN_W, heightDp = DESIGN_H, locale = "ja")
@Composable
private fun JapanesePreview() = KudosPage(language = AppLanguage.JA)

@Preview(name = "Full page - font scale 1.3", widthDp = DESIGN_W, heightDp = DESIGN_H, fontScale = 1.3f)
@Composable
private fun LargeFontPreview() = KudosPage()
