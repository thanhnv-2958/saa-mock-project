package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Sample data of the Write Kudo previews: the texts of the Figma frame 6885:9883, the names of the Kudos tab frame for the pickers. */
internal val PreviewNoActions = WriteKudoActions(
    onBack = {}, onRecipientFieldTap = {}, onRecipientTextChange = {}, onRecipientPicked = {}, onRecipientPickerDismiss = {},
    onTitleChange = {}, onContentChange = {}, onNicknameChange = {}, onFieldBlur = {}, onCommunityStandards = {},
    onAddHashtagTap = {}, onHashtagPicked = {}, onHashtagPickerDismiss = {}, onRemoveHashtag = {}, onAddImageTap = {},
    onRemoveImage = {}, onAnonymousChange = {}, onCancel = {}, onSend = {},
    onFormatToggle = {}, onLinkUrlChange = {}, onLinkConfirm = {}, onLinkDismiss = {}, onMentionPicked = {},
)

/** The slot draws nothing: the grey tiles of photos that are loading or failed. */
internal val PreviewNoThumbnail: WriteKudoThumbnail = { _, _ -> }

/** A stand-in for loaded photos. */
internal val PreviewPhotoThumbnail: WriteKudoThumbnail = { _, modifier ->
    Box(modifier.background(Brush.linearGradient(listOf(Color(0xFF8C6A3F), Color(0xFFD9C7A0)))))
}

internal val PreviewRecipients = listOf(
    WriteKudoRecipientUi("r1", "Dương Huỳnh Xuân Nhật", "CECV10"),
    WriteKudoRecipientUi("r2", "Huỳnh Dương Xuân", "CECV10"),
    WriteKudoRecipientUi("r3", "Dương Xuân Huỳnh", "CEV1"),
)

internal val PreviewHashtagOptions = listOf("Dedicated", "Inspring", "Teamwork", "Creative").mapIndexed { i, n -> WriteKudoHashtagUi("o$i", n) }

private val FigmaHashtags = listOf("BE OPTIMISTIC", "WASSHOI", "BE A TEAM").mapIndexed { i, n -> WriteKudoHashtagUi("h$i", n) }

/** Opening state: empty form, Gửi đi disabled, no errors. */
internal val PreviewEmptyForm = WriteKudoScreenUi(
    recipientText = "", recipientPicker = null, title = "", content = "", hashtags = emptyList(), hashtagPicker = null,
    canAddHashtag = true, imageUris = emptyList(), canAddImage = true, isAnonymous = false, nickname = "", errors = emptyMap(),
    sendButton = WriteKudoSendButtonUi.Disabled, locked = false, activeFormats = emptySet(), linkDialog = null, mentionPopup = null,
)

/** The Figma sample: chosen recipient, 3 hashtags, 5 photos, anonymous on with "Doraemon". */
internal val PreviewFilledForm = PreviewEmptyForm.copy(
    recipientText = "Dương Huỳnh Xuân Nhật",
    content = "Tôi rất chi là quý bạn",
    hashtags = FigmaHashtags,
    imageUris = List(5) { "preview/${it + 1}.jpg" },
    canAddImage = false,
    isAnonymous = true,
    nickname = "Doraemon",
    sendButton = WriteKudoSendButtonUi.Enabled,
)

internal val PreviewFullHashtags = PreviewFilledForm.copy(
    hashtags = List(5) { WriteKudoHashtagUi("f$it", listOf("BE OPTIMISTIC", "WASSHOI", "BE A TEAM", "DEDICATED", "INSPRING")[it]) },
    canAddHashtag = false,
)

internal val PreviewAllErrors = PreviewEmptyForm.copy(
    errors = mapOf(
        WriteKudoFieldUi.Recipient to WriteKudoFieldErrorUi.Required,
        WriteKudoFieldUi.Title to WriteKudoFieldErrorUi.Required,
        WriteKudoFieldUi.Content to WriteKudoFieldErrorUi.Required,
        WriteKudoFieldUi.Hashtags to WriteKudoFieldErrorUi.Required,
        WriteKudoFieldUi.Nickname to WriteKudoFieldErrorUi.Required,
    ),
    isAnonymous = true,
)

internal val PreviewTooLongErrors = PreviewFilledForm.copy(
    title = "Danh hiệu dài quá giới hạn một trăm ký tự của trường này, danh hiệu dài quá giới hạn một trăm ký tự của trường",
    errors = mapOf(
        WriteKudoFieldUi.Title to WriteKudoFieldErrorUi.TooLong,
        WriteKudoFieldUi.Content to WriteKudoFieldErrorUi.TooLong,
        WriteKudoFieldUi.Nickname to WriteKudoFieldErrorUi.TooLong,
    ),
    sendButton = WriteKudoSendButtonUi.Disabled,
)

internal val PreviewSending = PreviewFilledForm.copy(sendButton = WriteKudoSendButtonUi.Sending, locked = true)

/** Rich text (F007): Bold + Italic active in the toolbar, the Figma sample text. */
internal val PreviewBoldItalicActive = PreviewFilledForm.copy(activeFormats = setOf(WriteKudoFormatUi.Bold, WriteKudoFormatUi.Italic))

/** Content over the raw limit: the red box and the RawTooLong line (BR-031). */
internal val PreviewRawTooLong = PreviewFilledForm.copy(
    errors = mapOf(WriteKudoFieldUi.Content to WriteKudoFieldErrorUi.RawTooLong),
    sendButton = WriteKudoSendButtonUi.Disabled,
)

/** Link dialog: just opened (no error, "Chèn" off), an invalid address typed, a valid one. example.com is the reserved sample domain. */
internal val PreviewLinkDialogEmpty = WriteKudoLinkDialogUi(url = "", showError = false, canInsert = false)
internal val PreviewLinkDialogInvalid = WriteKudoLinkDialogUi(url = "example.com", showError = true, canInsert = false)
internal val PreviewLinkDialogValid = WriteKudoLinkDialogUi(url = "https://example.com", showError = false, canInsert = true)
