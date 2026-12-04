package com.thanhdnv.saa.ui.awards.components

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

private const val DESIGN_W = 375
private const val DESIGN_H = 812
private const val BOTTOM_SCROLL_PX = 8000 // clamped to the end of the content

/** The body at the design width under the header and the key-visual, as the screen draws it. 44 stands in for the iOS status bar. */
@Composable
private fun AwardsPage(
    detail: AwardsDetailUi,
    scrollPx: Int = 0,
    language: AppLanguage = AppLanguage.VN,
    menuOpen: Boolean = false,
) = SaaTheme {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.fillMaxSize().verticalScroll(ScrollState(scrollPx))) {
            AwardsBackground(Modifier.align(Alignment.TopStart))
            Column {
                Spacer(Modifier.height(44.dp))
                ShellHeader(language, {}, {}, {}, hasUnread = true)
                Spacer(Modifier.height(40.dp))
                AwardsBodyLayout(detail, {}, {}, {}, Modifier, menuInitiallyExpanded = menuOpen)
            }
        }
    }
}

@Preview(name = "MVP - top (VN)", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun MvpTopPreview() = AwardsPage(previewContent(PreviewMvp))

@Preview(name = "MVP - bottom (VN)", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun MvpBottomPreview() = AwardsPage(previewContent(PreviewMvp), scrollPx = BOTTOM_SCROLL_PX)

@Preview(name = "Signature - 2 prizes", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun SignaturePreview() = AwardsPage(previewContent(PreviewSignature), scrollPx = BOTTOM_SCROLL_PX)

@Preview(name = "No prizes - block hidden", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun NoPrizesPreview() = AwardsPage(previewContent(PreviewTopProject.copy(prizes = emptyList())), scrollPx = BOTTOM_SCROLL_PX)

@Preview(name = "Menu open", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun MenuOpenPreview() = AwardsPage(previewContent(PreviewTopProject), menuOpen = true)

@Preview(name = "Loading", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun LoadingPreview() = AwardsPage(AwardsDetailUi.Loading)

@Preview(name = "Blank + reload hint", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun BlankHintPreview() = AwardsPage(AwardsDetailUi.Blank(showReloadHint = true))

@Preview(name = "No awards", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun NoAwardsPreview() = AwardsPage(AwardsDetailUi.NoAwards)

@Preview(name = "MVP - top (EN)", widthDp = DESIGN_W, heightDp = DESIGN_H, locale = "en")
@Composable
private fun MvpTopEnglishPreview() = AwardsPage(previewContent(PreviewMvp), language = AppLanguage.EN)

@Preview(name = "MVP - top (JA)", widthDp = DESIGN_W, heightDp = DESIGN_H, locale = "ja")
@Composable
private fun MvpTopJapanesePreview() = AwardsPage(previewContent(PreviewMvp), language = AppLanguage.JA)

@Preview(name = "MVP - font scale 1.3", widthDp = DESIGN_W, heightDp = DESIGN_H, fontScale = 1.3f)
@Composable
private fun MvpLargeFontPreview() = AwardsPage(previewContent(PreviewMvp))
