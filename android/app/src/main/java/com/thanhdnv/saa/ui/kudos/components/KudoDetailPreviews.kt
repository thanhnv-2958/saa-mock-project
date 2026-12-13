package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.ui.theme.SaaTheme

private const val DETAIL_H = 924 // the design frame is 375 x 924

/** The slot draws nothing: the grey tiles of an image that is loading or failed (BR-017). */
private val NoImage: KudoImageContent = { _, _, _ -> }

/** A stand-in for a loaded photo, to see the viewer with an image in the frame. */
private val FakePhoto: KudoImageContent = { _, _, modifier ->
    Box(modifier.background(Brush.linearGradient(listOf(Color(0xFF8C6A3F), Color(0xFFD9C7A0)))))
}

private val PreviewDetailActions = KudoDetailActions({}, {}, { _ -> }, { _ -> }, {})

private fun images(count: Int) = List(count) { KudoImageUi("preview/${it + 1}.jpg") }

private fun content(
    card: KudosCardUi = PreviewDetailCard,
    imageCount: Int = 5,
    refreshing: Boolean = false,
) = KudoDetailScreenUi(KudosBlockUi.Content(KudoDetailCardUi(card, images(imageCount))), refreshing)

/** The screen at the design size; 47 stands in for the iOS status bar (node StatusBar 6885:10134, the title row starts at y 47). */
@Composable
private fun DetailPage(ui: KudoDetailScreenUi = content(), scrollPx: Int = 0, imageContent: KudoImageContent = NoImage) = SaaTheme {
    KudoDetailScreenContent(ui, rememberScrollState(scrollPx), PreviewDetailActions, imageContent, 47.dp)
}

@Preview(name = "Content (5 images)", widthDp = DESIGN_W, heightDp = DETAIL_H)
@Composable
private fun ContentPreview() = DetailPage()

@Preview(name = "Anonymous sender", widthDp = DESIGN_W, heightDp = DETAIL_H)
@Composable
private fun AnonymousPreview() = DetailPage(content(PreviewDetailAnonymousCard))

@Preview(name = "Scrolled (bar pinned)", widthDp = DESIGN_W, heightDp = 560)
@Composable
private fun ScrolledPreview() = DetailPage(scrollPx = 400)

@Preview(name = "Anonymous, scrolled", widthDp = DESIGN_W, heightDp = 560)
@Composable
private fun AnonymousScrolledPreview() = DetailPage(content(PreviewDetailAnonymousCard), scrollPx = 400)

@Preview(name = "0 images (no strip, no gap)", widthDp = DESIGN_W, heightDp = DETAIL_H)
@Composable
private fun NoImagesPreview() = DetailPage(content(imageCount = 0))

@Preview(name = "1 image", widthDp = DESIGN_W, heightDp = DETAIL_H)
@Composable
private fun OneImagePreview() = DetailPage(content(imageCount = 1))

@Preview(name = "Own Kudos (heart disabled)", widthDp = DESIGN_W, heightDp = DETAIL_H)
@Composable
private fun OwnKudosPreview() = DetailPage(
    content(PreviewDetailCard.copy(heart = KudosHeartUi(count = 10, hearted = false, pending = false, enabled = false))),
)

@Preview(name = "Loading", widthDp = DESIGN_W, heightDp = DETAIL_H)
@Composable
private fun LoadingPreview() = DetailPage(KudoDetailScreenUi(KudosBlockUi.Loading, isRefreshing = false))

@Preview(name = "Not found", widthDp = DESIGN_W, heightDp = DETAIL_H)
@Composable
private fun NotFoundPreview() = DetailPage(KudoDetailScreenUi(KudosBlockUi.Content(null), isRefreshing = false))

@Preview(name = "Blank, no hint", widthDp = DESIGN_W, heightDp = DETAIL_H)
@Composable
private fun BlankPreview() = DetailPage(KudoDetailScreenUi(KudosBlockUi.Blank(showReloadHint = false), isRefreshing = false))

@Preview(name = "Blank, reload hint", widthDp = DESIGN_W, heightDp = DETAIL_H)
@Composable
private fun BlankHintPreview() = DetailPage(KudoDetailScreenUi(KudosBlockUi.Blank(showReloadHint = true), isRefreshing = false))

@Preview(name = "Refreshing (card stays)", widthDp = DESIGN_W, heightDp = DETAIL_H)
@Composable
private fun RefreshingPreview() = DetailPage(content(refreshing = true))

@Preview(name = "List card, anonymous sender", widthDp = DESIGN_W, heightDp = 320)
@Composable
private fun ListCardAnonymousPreview() = SaaTheme {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(20.dp)) {
        KudosCard(PreviewDetailAnonymousCard, {}, {}, {}, {}, {})
    }
}

@Preview(name = "Viewer, image 3 of 5", widthDp = DESIGN_W, heightDp = DETAIL_H)
@Composable
private fun ViewerPreview() = SaaTheme { KudoImageViewerContent(images(5), startIndex = 2, FakePhoto, onClose = {}) }

@Preview(name = "Viewer, failed image (grey frame)", widthDp = DESIGN_W, heightDp = DETAIL_H)
@Composable
private fun ViewerFailedPreview() = SaaTheme { KudoImageViewerContent(images(5), startIndex = 2, NoImage, onClose = {}) }

@Preview(name = "EN", widthDp = DESIGN_W, heightDp = DETAIL_H, locale = "en")
@Composable
private fun EnglishPreview() = DetailPage(content(PreviewDetailAnonymousCard))

@Preview(name = "JA", widthDp = DESIGN_W, heightDp = DETAIL_H, locale = "ja")
@Composable
private fun JapanesePreview() = DetailPage(content(PreviewDetailAnonymousCard))

@Preview(name = "Font scale 1.3", widthDp = DESIGN_W, heightDp = DETAIL_H, fontScale = 1.3f)
@Composable
private fun LargeFontPreview() = DetailPage()
