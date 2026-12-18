package com.thanhdnv.saa.ui.kudos.write

import com.thanhdnv.saa.kudos.KUDO_IMAGES_MAX
import com.thanhdnv.saa.kudos.write.KUDOS_HASHTAGS_MAX
import com.thanhdnv.saa.kudos.write.MentionSuggestions
import com.thanhdnv.saa.kudos.write.OptionsState
import com.thanhdnv.saa.kudos.write.RecipientOption
import com.thanhdnv.saa.kudos.write.WriteKudoField
import com.thanhdnv.saa.kudos.write.WriteKudoFieldError
import com.thanhdnv.saa.kudos.write.WriteKudoFormState
import com.thanhdnv.saa.kudos.write.WriteKudoPhase
import com.thanhdnv.saa.kudos.write.WriteKudoValidation
import com.thanhdnv.saa.kudos.write.filterRecipients
import com.thanhdnv.saa.kudos.write.mentionSuggestions
import com.thanhdnv.saa.kudos.write.validateWriteKudo
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoFieldErrorUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoFieldUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoFormatUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoHashtagUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoLinkDialogUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoPickerUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoRecipientUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoScreenUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoSendButtonUi

/**
 * The Write Kudo form as drawn (F007 DEC-014..DEC-019, DEC-021..DEC-023), from [WriteKudoFormState], its [WriteKudoValidation]
 * and the formats the content editor reports at its caret. Pure, so every rule is a JVM test: the recipient field shows the
 * chosen name, or what is typed while its picker is open; both pickers are null when closed, a spinner while their list loads,
 * else the rows (recipients filtered by the query, hashtags without the chosen ones); the "@" list follows SM-006 on the same
 * recipient list; the add buttons hide at five; errors are the validator's, for touched fields only (FR-320), the content's raw
 * bound with its own message (BR-031); "Gửi đi" is a spinner while sending, enabled when the form is valid, else disabled;
 * sending locks the form.
 */
internal object WriteKudoUiMapper {
    fun toUi(
        form: WriteKudoFormState,
        activeFormats: Set<WriteKudoFormatUi>,
        validation: WriteKudoValidation = validateWriteKudo(form),
    ): WriteKudoScreenUi {
        val sending = form.phase != WriteKudoPhase.Editing
        return WriteKudoScreenUi(
            recipientText = if (form.recipientPickerOpen) form.recipientQuery else form.recipient?.fullName.orEmpty(),
            recipientPicker = recipientPicker(form),
            title = form.title,
            content = form.content,
            hashtags = form.hashtags.map { WriteKudoHashtagUi(it.id, it.name) },
            hashtagPicker = hashtagPicker(form),
            canAddHashtag = form.hashtags.size < KUDOS_HASHTAGS_MAX,
            imageUris = form.imageUris,
            canAddImage = form.imageUris.size < KUDO_IMAGES_MAX,
            isAnonymous = form.isAnonymous,
            nickname = form.nickname,
            errors = validation.errors.filterKeys { it in form.touched }
                .entries.associate { (field, error) -> field.toUi() to error.toUi() },
            sendButton = when {
                sending -> WriteKudoSendButtonUi.Sending
                validation.canSend -> WriteKudoSendButtonUi.Enabled
                else -> WriteKudoSendButtonUi.Disabled
            },
            locked = sending,
            activeFormats = activeFormats,
            linkDialog = form.linkDialog?.let { WriteKudoLinkDialogUi(it.url, it.showError, it.canInsert) },
            mentionPopup = when (val list = form.mentionSuggestions()) {
                null -> null
                MentionSuggestions.Loading -> WriteKudoPickerUi.Loading
                MentionSuggestions.Failed -> WriteKudoPickerUi.Error
                is MentionSuggestions.Rows -> WriteKudoPickerUi.Ready(list.items.map { it.toUi() })
            },
        )
    }

    private fun recipientPicker(form: WriteKudoFormState): WriteKudoPickerUi<WriteKudoRecipientUi>? {
        if (!form.recipientPickerOpen) return null
        val loaded = form.recipients as? OptionsState.Loaded ?: return WriteKudoPickerUi.Loading
        val rows = filterRecipients(loaded.items, form.recipientQuery)
        return WriteKudoPickerUi.Ready(rows.map { it.toUi() })
    }

    private fun RecipientOption.toUi() = WriteKudoRecipientUi(id, fullName, departmentCode)

    private fun hashtagPicker(form: WriteKudoFormState): WriteKudoPickerUi<WriteKudoHashtagUi>? {
        if (!form.hashtagPickerOpen) return null
        val loaded = form.hashtagOptions as? OptionsState.Loaded ?: return WriteKudoPickerUi.Loading
        val chosen = form.hashtags.mapTo(HashSet()) { it.id }
        return WriteKudoPickerUi.Ready(loaded.items.filter { it.id !in chosen }.map { WriteKudoHashtagUi(it.id, it.name) })
    }

    private fun WriteKudoField.toUi() = when (this) {
        WriteKudoField.Recipient -> WriteKudoFieldUi.Recipient
        WriteKudoField.Title -> WriteKudoFieldUi.Title
        WriteKudoField.Content -> WriteKudoFieldUi.Content
        WriteKudoField.Hashtags -> WriteKudoFieldUi.Hashtags
        WriteKudoField.Nickname -> WriteKudoFieldUi.Nickname
    }

    private fun WriteKudoFieldError.toUi() = when (this) {
        WriteKudoFieldError.Required -> WriteKudoFieldErrorUi.Required
        WriteKudoFieldError.TooLong -> WriteKudoFieldErrorUi.TooLong
        WriteKudoFieldError.RawTooLong -> WriteKudoFieldErrorUi.RawTooLong
    }
}

/** The form field behind a UI field: the blur of Title, Content or Nickname (FR-320). */
internal fun WriteKudoFieldUi.toField() = when (this) {
    WriteKudoFieldUi.Recipient -> WriteKudoField.Recipient
    WriteKudoFieldUi.Title -> WriteKudoField.Title
    WriteKudoFieldUi.Content -> WriteKudoField.Content
    WriteKudoFieldUi.Hashtags -> WriteKudoField.Hashtags
    WriteKudoFieldUi.Nickname -> WriteKudoField.Nickname
}
