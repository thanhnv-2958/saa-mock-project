package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thanhdnv.saa.ui.kudos.components.drawKudosQuoteBars
import com.thanhdnv.saa.ui.kudos.components.rememberKudosRichTextStyle
import com.thanhdnv.saa.ui.theme.SaaTheme

private const val DESIGN_W = 375
private const val FORM_H = 1010

/** The screen at the design width (47 stands in for the status bar), as in [WriteKudoPreviews]. */
@Composable
private fun WritePage(ui: WriteKudoScreenUi) = SaaTheme {
    WriteKudoScreenContent(ui, androidx.compose.foundation.rememberScrollState(), PreviewNoActions, PreviewNoThumbnail, 47.dp)
}

// Rich text (F007, phase 04). The editor itself is the plain field until phase 08, so these show the toolbar, the dialog, the popup
// box, the error and the shared text look; the popup and dialog windows may not draw in a preview, their boxes are drawn in place.

/** The three toolbar states on the card colour: nothing active, Bold + Italic active, locked (sending) with Bold active. */
@Preview(name = "Toolbar - none, Bold+Italic active, locked", widthDp = 330, heightDp = 110)
@Composable
private fun ToolbarStatesPreview() = SaaTheme {
    Column(Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WriteKudoToolbar(false, emptySet(), {}, {})
        WriteKudoToolbar(false, setOf(WriteKudoFormatUi.Bold, WriteKudoFormatUi.Italic), {}, {})
        WriteKudoToolbar(true, setOf(WriteKudoFormatUi.Bold), {}, {})
    }
}

@Preview(name = "Toolbar - all six active (Link is a button)", widthDp = 330, heightDp = 48)
@Composable
private fun ToolbarAllActivePreview() = SaaTheme {
    Box(Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(8.dp)) {
        WriteKudoToolbar(false, WriteKudoFormatUi.entries.toSet(), {}, {})
    }
}

@Preview(name = "Link dialog - empty", widthDp = DESIGN_W, heightDp = 300)
@Composable
private fun LinkDialogEmptyPreview() = SaaTheme { WriteKudoLinkDialog(PreviewLinkDialogEmpty, {}, {}, {}) }

@Preview(name = "Link dialog - invalid address", widthDp = DESIGN_W, heightDp = 300)
@Composable
private fun LinkDialogInvalidPreview() = SaaTheme { WriteKudoLinkDialog(PreviewLinkDialogInvalid, {}, {}, {}) }

@Preview(name = "Link dialog - valid address", widthDp = DESIGN_W, heightDp = 300)
@Composable
private fun LinkDialogValidPreview() = SaaTheme { WriteKudoLinkDialog(PreviewLinkDialogValid, {}, {}, {}) }

/** The dialog body in place (title row and buttons are the stock AlertDialog): empty, invalid, valid. */
@Preview(name = "Link dialog body - empty, invalid, valid", widthDp = 280, heightDp = 240)
@Composable
private fun LinkDialogBodyPreview() = SaaTheme {
    Column(Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        listOf(PreviewLinkDialogEmpty, PreviewLinkDialogInvalid, PreviewLinkDialogValid).forEach { WriteKudoLinkDialogBody(it, {}, {}) }
    }
}

/** The popup box at the content box width, on the card colour: Loading, the error row, three rows, one row. Nothing-found draws no popup. */
@Preview(name = "Mention popup - loading, error, ready, ready(1)", widthDp = 330, heightDp = 400)
@Composable
private fun MentionPopupPreview() = SaaTheme {
    Column(Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WriteKudoMentionMenu(WriteKudoPickerUi.Loading, 314.dp, {})
        WriteKudoMentionMenu(WriteKudoPickerUi.Error, 314.dp, {})
        WriteKudoMentionMenu(WriteKudoPickerUi.Ready(PreviewRecipients), 314.dp, {})
        WriteKudoMentionMenu(WriteKudoPickerUi.Ready(PreviewRecipients.take(1)), 314.dp, {})
    }
}

@Preview(name = "Content error - raw too long", widthDp = DESIGN_W, heightDp = FORM_H)
@Composable
private fun RawTooLongPreview() = WritePage(PreviewRawTooLong)

@Preview(name = "Rich text VN - toolbar active", widthDp = DESIGN_W, heightDp = FORM_H)
@Composable
private fun RichVietnamesePreview() = WritePage(PreviewBoldItalicActive)

@Preview(name = "Rich text EN - toolbar active, raw too long", widthDp = DESIGN_W, heightDp = FORM_H, locale = "en")
@Composable
private fun RichEnglishPreview() = WritePage(PreviewRawTooLong.copy(activeFormats = setOf(WriteKudoFormatUi.Quote)))

@Preview(name = "Rich text JA - toolbar active, raw too long", widthDp = DESIGN_W, heightDp = FORM_H, locale = "ja")
@Composable
private fun RichJapanesePreview() = WritePage(PreviewRawTooLong.copy(activeFormats = setOf(WriteKudoFormatUi.Quote)))

@Preview(name = "Rich text - font scale 1.3", widthDp = DESIGN_W, heightDp = 1300, fontScale = 1.3f)
@Composable
private fun RichLargeFontPreview() = WritePage(PreviewRawTooLong.copy(activeFormats = setOf(WriteKudoFormatUi.Bold, WriteKudoFormatUi.Link)))

/** The shared look (KudosRichTextStyle): link, mention, a numbered item with its hanging indent, and a quote with its accent bar. */
@Preview(name = "Rich text look - link, mention, numbered, quote", widthDp = 330, heightDp = 190)
@Composable
private fun RichTextLookPreview() = SaaTheme {
    val style = rememberKudosRichTextStyle()
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val quote = "Tôi rất chi là quý bạn"
    val text = buildAnnotatedString {
        withStyle(style.mentionSpanStyle) { append("@Dương Huỳnh Xuân Nhật") }
        append(" cảm ơn bạn, xem ")
        withStyle(style.linkSpanStyle) { append("liên kết này") }
        append("\n")
        withStyle(ParagraphStyle(textIndent = TextIndent(0.sp, style.numberedIndent))) { append("1. $quote\n2. Hashtag\n") }
        withStyle(ParagraphStyle(textIndent = TextIndent(style.quoteIndent, style.quoteIndent))) { append(quote) }
    }
    Text(
        text = text,
        modifier = Modifier.background(Color.White).padding(8.dp).drawKudosQuoteBars(layout, listOf(text.length - quote.length until text.length)),
        style = writeKudoText(),
        color = MaterialTheme.colorScheme.onPrimary,
        onTextLayout = { layout = it },
    )
}
