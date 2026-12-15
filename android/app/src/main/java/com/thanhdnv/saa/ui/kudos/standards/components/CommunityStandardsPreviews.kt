package com.thanhdnv.saa.ui.kudos.standards.components

import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.ui.kudos.components.DESIGN_W
import com.thanhdnv.saa.ui.theme.SaaTheme

private const val SCREEN_H = 812
private const val FULL_PAGE_H = 1241 // 47 status bar + 48 bar + 21 + 64 logo + 24 + 676 + 12 + 1 + 12 + 320 + 16 (design frame 1238, title row 3 lower)
private const val END_OF_PAGE = 10_000 // clamps to the real end: the contact line sits at the bottom

/** The screen at the design size; 47 stands in for the iOS status bar (node StatusBar 6885:10811, the title row starts at y 47). */
@Composable
private fun StandardsPage(scrollPx: Int = 0) = SaaTheme {
    CommunityStandardsContent(rememberScrollState(scrollPx), onBack = {}, statusBarHeight = 47.dp)
}

@Preview(name = "Top (VN)", widthDp = DESIGN_W, heightDp = SCREEN_H)
@Composable
private fun TopPreview() = StandardsPage()

@Preview(name = "Full page (VN)", widthDp = DESIGN_W, heightDp = FULL_PAGE_H)
@Composable
private fun FullPagePreview() = StandardsPage()

@Preview(name = "Scrolled to the contact line", widthDp = DESIGN_W, heightDp = SCREEN_H)
@Composable
private fun ScrolledToContactPreview() = StandardsPage(END_OF_PAGE)

@Preview(name = "Mid scroll (bar pinned)", widthDp = DESIGN_W, heightDp = SCREEN_H)
@Composable
private fun MidScrollPreview() = StandardsPage(600)

@Preview(name = "EN", locale = "en", widthDp = DESIGN_W, heightDp = SCREEN_H)
@Composable
private fun EnglishPreview() = StandardsPage()

@Preview(name = "JA", locale = "ja", widthDp = DESIGN_W, heightDp = SCREEN_H)
@Composable
private fun JapanesePreview() = StandardsPage()

@Preview(name = "Font scale 1.3 (top)", fontScale = 1.3f, widthDp = DESIGN_W, heightDp = SCREEN_H)
@Composable
private fun LargeFontTopPreview() = StandardsPage()

@Preview(name = "Font scale 1.3 (end)", fontScale = 1.3f, widthDp = DESIGN_W, heightDp = SCREEN_H)
@Composable
private fun LargeFontEndPreview() = StandardsPage(END_OF_PAGE)
