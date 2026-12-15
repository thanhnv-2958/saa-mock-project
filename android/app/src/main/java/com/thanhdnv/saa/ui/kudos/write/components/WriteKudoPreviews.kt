package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.ui.theme.SaaTheme

private const val DESIGN_W = 375
private const val FORM_H = 1010 // design frame 6885:9883 is 375 x 812; the form scrolls, so the previews show it whole

/** The screen at the design width; 47 stands in for the iOS status bar (the title row starts at y 47). */
@Composable
private fun WritePage(
    ui: WriteKudoScreenUi,
    thumbnail: WriteKudoThumbnail = PreviewNoThumbnail,
    scrollPx: Int = 0,
) = SaaTheme {
    WriteKudoScreenContent(ui, rememberScrollState(scrollPx), PreviewNoActions, thumbnail, 47.dp)
}

@Preview(name = "Empty (opening state)", widthDp = DESIGN_W, heightDp = FORM_H)
@Composable
private fun EmptyPreview() = WritePage(PreviewEmptyForm)

@Preview(name = "Filled (Figma sample)", widthDp = DESIGN_W, heightDp = 812 + 190)
@Composable
private fun FilledPreview() = WritePage(PreviewFilledForm)

@Preview(name = "Filled, photos drawn", widthDp = DESIGN_W, heightDp = 812 + 190)
@Composable
private fun FilledPhotosPreview() = WritePage(PreviewFilledForm, PreviewPhotoThumbnail)

@Preview(name = "Recipient picker - loading", widthDp = DESIGN_W, heightDp = 560)
@Composable
private fun RecipientLoadingPreview() = WritePage(PreviewEmptyForm.copy(recipientPicker = WriteKudoPickerUi.Loading))

@Preview(name = "Recipient picker - ready", widthDp = DESIGN_W, heightDp = 560)
@Composable
private fun RecipientReadyPreview() =
    WritePage(PreviewEmptyForm.copy(recipientText = "Dương", recipientPicker = WriteKudoPickerUi.Ready(PreviewRecipients)))

@Preview(name = "Recipient picker - nothing found", widthDp = DESIGN_W, heightDp = 560)
@Composable
private fun RecipientEmptyPreview() =
    WritePage(PreviewEmptyForm.copy(recipientText = "zzz", recipientPicker = WriteKudoPickerUi.Ready(emptyList())))

@Preview(name = "Hashtag picker", widthDp = DESIGN_W, heightDp = FORM_H)
@Composable
private fun HashtagPickerPreview() =
    WritePage(PreviewFilledForm.copy(hashtagPicker = WriteKudoPickerUi.Ready(PreviewHashtagOptions)))

@Preview(name = "5 hashtags (add hidden)", widthDp = DESIGN_W, heightDp = FORM_H)
@Composable
private fun FullHashtagsPreview() = WritePage(PreviewFullHashtags)

@Preview(name = "5 images (add hidden)", widthDp = DESIGN_W, heightDp = FORM_H)
@Composable
private fun FullImagesPreview() = WritePage(PreviewFilledForm, PreviewPhotoThumbnail)

@Preview(name = "Errors - required", widthDp = DESIGN_W, heightDp = FORM_H)
@Composable
private fun RequiredErrorsPreview() = WritePage(PreviewAllErrors)

@Preview(name = "Errors - too long", widthDp = DESIGN_W, heightDp = FORM_H)
@Composable
private fun TooLongErrorsPreview() = WritePage(PreviewTooLongErrors)

@Preview(name = "Sending (locked)", widthDp = DESIGN_W, heightDp = FORM_H)
@Composable
private fun SendingPreview() = WritePage(PreviewSending, PreviewPhotoThumbnail)

@Preview(name = "Scrolled (bar pinned, buttons)", widthDp = DESIGN_W, heightDp = 560)
@Composable
private fun ScrolledPreview() = WritePage(PreviewFilledForm, scrollPx = 1200)

@Preview(name = "EN", widthDp = DESIGN_W, heightDp = FORM_H, locale = "en")
@Composable
private fun EnglishPreview() = WritePage(PreviewFilledForm)

@Preview(name = "JA", widthDp = DESIGN_W, heightDp = FORM_H, locale = "ja")
@Composable
private fun JapanesePreview() = WritePage(PreviewFilledForm)

@Preview(name = "Font scale 1.3", widthDp = DESIGN_W, heightDp = 1300, fontScale = 1.3f)
@Composable
private fun LargeFontPreview() = WritePage(PreviewFilledForm)

/** The dropdown boxes alone (a popup window does not draw in a preview), at their real width on the card colour. */
@Preview(name = "Picker menus (loading, rows, empty, hashtags)", widthDp = 260, heightDp = 560)
@Composable
private fun PickerMenusPreview() = SaaTheme {
    Column(Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(12.dp)) {
        val row: @Composable (WriteKudoRecipientUi) -> Unit = { WriteKudoRecipientOption(it) {} }
        WriteKudoPickerMenuContent(WriteKudoPickerUi.Loading, WriteKudoFieldWidth, null, row)
        WriteKudoPickerMenuContent(WriteKudoPickerUi.Ready(PreviewRecipients), WriteKudoFieldWidth, null, row)
        WriteKudoPickerMenuContent(WriteKudoPickerUi.Ready(emptyList()), WriteKudoFieldWidth, "Không tìm thấy Sunner nào.", row)
        WriteKudoPickerMenuContent(WriteKudoPickerUi.Ready(PreviewHashtagOptions), WriteKudoHashtagPickerWidth, null) {
            WriteKudoHashtagOption(it) {}
        }
    }
}
