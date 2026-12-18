package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

data class WriteKudoRecipientUi(val id: String, val name: String, val departmentCode: String)

data class WriteKudoHashtagUi(val id: String, val name: String) // name without "#"; the chip draws "#"

enum class WriteKudoFieldUi { Recipient, Title, Content, Hashtags, Nickname }

enum class WriteKudoFieldErrorUi { Required, TooLong, RawTooLong } // TooLong only for Title, Content, Nickname; RawTooLong: Content only (BR-031)

/** Toolbar order = Figma order (6885:9918). Link opens the URL dialog; the other five toggle a style on the selection or the caret. */
enum class WriteKudoFormatUi { Bold, Italic, Strike, NumberedList, Link, Quote }

/** The open link dialog (DEC-022): the URL typed so far, the error line (only after an invalid address) and whether "Chèn" is enabled. */
data class WriteKudoLinkDialogUi(val url: String, val showError: Boolean, val canInsert: Boolean)

/** Open picker: Loading = spinner; Ready = rows already filtered (recipients) or without the chosen ones (hashtags); Error = the "@" list failed (one non-interactive row). */
sealed interface WriteKudoPickerUi<out T> {
    data object Loading : WriteKudoPickerUi<Nothing>

    data object Error : WriteKudoPickerUi<Nothing>

    data class Ready<T>(val rows: List<T>) : WriteKudoPickerUi<T>
}

enum class WriteKudoSendButtonUi { Disabled, Enabled, Sending } // DEC-014

data class WriteKudoScreenUi(
    val recipientText: String, // E05: chosen name, or what the user is typing while the picker is open
    val recipientPicker: WriteKudoPickerUi<WriteKudoRecipientUi>?, // null = closed; Ready(empty) = "Không tìm thấy Sunner nào."
    val title: String,
    val content: String,
    val hashtags: List<WriteKudoHashtagUi>, // chosen, in order, 0..5
    val hashtagPicker: WriteKudoPickerUi<WriteKudoHashtagUi>?, // null = closed
    val canAddHashtag: Boolean, // DEC-016
    val imageUris: List<String>, // local picker URIs, 0..5, position = index + 1
    val canAddImage: Boolean, // DEC-019
    val isAnonymous: Boolean,
    val nickname: String, // shown only when isAnonymous (DEC-015)
    val errors: Map<WriteKudoFieldUi, WriteKudoFieldErrorUi>, // touched fields only (FR-320); empty on open
    val sendButton: WriteKudoSendButtonUi,
    val locked: Boolean, // sending: inputs read-only, Huỷ disabled, toolbar inert (FR-421)
    val activeFormats: Set<WriteKudoFormatUi>, // DEC-021: formats at the caret or selection, from the editor
    val linkDialog: WriteKudoLinkDialogUi?, // null = closed
    val mentionPopup: WriteKudoPickerUi<WriteKudoRecipientUi>?, // DEC-023: null = hidden; Ready(empty) also draws nothing
)

data class WriteKudoActions(
    val onBack: () -> Unit, // top-bar back (E01)
    val onRecipientFieldTap: () -> Unit, // opens E06 (first open loads; a failed load retries)
    val onRecipientTextChange: (String) -> Unit,
    val onRecipientPicked: (id: String) -> Unit,
    val onRecipientPickerDismiss: () -> Unit, // counts as leaving the field (touched)
    val onTitleChange: (String) -> Unit,
    val onContentChange: (String) -> Unit,
    val onNicknameChange: (String) -> Unit,
    val onFieldBlur: (WriteKudoFieldUi) -> Unit, // focus lost on Title, Content, Nickname
    val onCommunityStandards: () -> Unit, // E10
    val onAddHashtagTap: () -> Unit,
    val onHashtagPicked: (id: String) -> Unit,
    val onHashtagPickerDismiss: () -> Unit,
    val onRemoveHashtag: (id: String) -> Unit,
    val onAddImageTap: () -> Unit, // 07 launches the Photo Picker
    val onRemoveImage: (index: Int) -> Unit,
    val onAnonymousChange: (Boolean) -> Unit,
    val onCancel: () -> Unit, // E21
    val onSend: () -> Unit, // E22, only fired when sendButton == Enabled
    val onFormatToggle: (WriteKudoFormatUi) -> Unit, // a toolbar tile (FR-315); Link opens the dialog
    val onLinkUrlChange: (String) -> Unit,
    val onLinkConfirm: () -> Unit, // "Chèn", only fired when linkDialog.canInsert
    val onLinkDismiss: () -> Unit, // "Huỷ", Back, tap outside
    val onMentionPicked: (id: String) -> Unit, // a row of the "@" list
)

/** Draws one local image into [modifier] (sized/clipped by the caller); draws nothing while loading or on error. */
typealias WriteKudoThumbnail = @Composable (uri: String, modifier: Modifier) -> Unit
