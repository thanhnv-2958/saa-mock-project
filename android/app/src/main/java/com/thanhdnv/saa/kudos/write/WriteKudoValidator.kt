package com.thanhdnv.saa.kudos.write

import com.thanhdnv.saa.kudos.richtext.KUDOS_CONTENT_RAW_MAX_LENGTH
import com.thanhdnv.saa.kudos.richtext.KudosRichTextRules

const val KUDOS_TITLE_MAX_LENGTH = 100
const val KUDOS_CONTENT_MAX_LENGTH = 1000
const val KUDOS_HASHTAGS_MAX = 5
const val ANONYMOUS_NAME_MAX_LENGTH = 50

/** [errors] holds every failing field, touched or not; the UI shows the touched ones only (FR-320). */
data class WriteKudoValidation(val errors: Map<WriteKudoField, WriteKudoFieldError>, val canSend: Boolean)

/**
 * BR-019, BR-031. Lengths count the trimmed text as UTF-16 units, which is never fewer than the characters the database
 * counts, so a form that passes here cannot hit the CHECK constraints. Content is Markdown: the 1000 limit counts what
 * a reader sees, and the stored string has its own 4000 bound.
 */
fun validateWriteKudo(form: WriteKudoFormState): WriteKudoValidation {
    val errors = buildMap {
        if (form.recipient == null) put(WriteKudoField.Recipient, WriteKudoFieldError.Required)
        textError(form.title, KUDOS_TITLE_MAX_LENGTH)?.let { put(WriteKudoField.Title, it) }
        contentError(form.content)?.let { put(WriteKudoField.Content, it) }
        if (form.hashtags.isEmpty()) put(WriteKudoField.Hashtags, WriteKudoFieldError.Required)
        if (form.isAnonymous) textError(form.nickname, ANONYMOUS_NAME_MAX_LENGTH)?.let { put(WriteKudoField.Nickname, it) }
    }
    return WriteKudoValidation(errors, canSend = errors.isEmpty())
}

private fun textError(text: String, max: Int): WriteKudoFieldError? {
    val length = text.trim().length
    return when {
        length == 0 -> WriteKudoFieldError.Required
        length > max -> WriteKudoFieldError.TooLong
        else -> null
    }
}

/** TooLong (visible) wins over RawTooLong; markers or blank blocks alone are Required. */
private fun contentError(markdown: String): WriteKudoFieldError? = when {
    !KudosRichTextRules.hasVisibleText(markdown) -> WriteKudoFieldError.Required
    KudosRichTextRules.visibleLength(markdown) > KUDOS_CONTENT_MAX_LENGTH -> WriteKudoFieldError.TooLong
    markdown.trim().length > KUDOS_CONTENT_RAW_MAX_LENGTH -> WriteKudoFieldError.RawTooLong
    else -> null
}
