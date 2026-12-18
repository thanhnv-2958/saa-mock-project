package com.thanhdnv.saa.kudos.write

import com.thanhdnv.saa.kudos.richtext.KudosRichTextRules
import java.util.UUID

enum class WriteKudoField { Recipient, Title, Content, Hashtags, Nickname }

/** [RawTooLong]: Content only - visible text fits but the Markdown (markers, link addresses, ids) exceeds the stored bound (BR-031). */
enum class WriteKudoFieldError { Required, TooLong, RawTooLong }

/** SM-005. `Sent` is not a phase: it is the [WriteKudoEvent.Sent] event followed by an immediate reset. */
enum class WriteKudoPhase { Editing, SendingKudo, UploadingImages }

/** A picker list: loaded on the first open, kept until the form is reset (F007 A2, A3). */
sealed interface OptionsState<out T> {
    data object Idle : OptionsState<Nothing>

    data object Loading : OptionsState<Nothing>

    data class Loaded<T>(val items: List<T>) : OptionsState<T>
}

/**
 * Everything the Write Kudo form holds. No Android types: image URIs are strings. [kudosId] is generated with the form
 * and kept across failed sends, so a resend is the same Kudos for the server (BR-030). [touched] names the fields whose
 * errors may show (FR-320); the validator itself judges every field. [mentionListFailed]: the Sunner list failed for the open
 * "@" session, so its popup shows the error instead of rows (until the query ends or a fresh "@" retries). [contentUnreadable]: the editor's last edit could not
 * be turned into Markdown (a bug), so [content] is older than the screen and is never sent until the editor reads again.
 */
data class WriteKudoFormState(
    val kudosId: String = UUID.randomUUID().toString(),
    val recipient: RecipientOption? = null,
    val recipientQuery: String = "",
    val recipientPickerOpen: Boolean = false,
    val title: String = "",
    val content: String = "",
    val hashtags: List<HashtagOption> = emptyList(),
    val hashtagPickerOpen: Boolean = false,
    val imageUris: List<String> = emptyList(),
    val isAnonymous: Boolean = false,
    val nickname: String = "",
    val touched: Set<WriteKudoField> = emptySet(),
    val phase: WriteKudoPhase = WriteKudoPhase.Editing,
    val recipients: OptionsState<RecipientOption> = OptionsState.Idle,
    val hashtagOptions: OptionsState<HashtagOption> = OptionsState.Idle,
    val linkDialog: LinkDialogState? = null,
    val mentionQuery: String? = null,
    val mentionListFailed: Boolean = false,
    val contentUnreadable: Boolean = false,
)

/** The Link dialog (DEC-022): an empty address disables "Chèn" without an error; the error shows once a wrong one is typed. */
data class LinkDialogState(val url: String = "") {
    val canInsert: Boolean get() = KudosRichTextRules.isAllowedLinkUrl(url)
    val showError: Boolean get() = url.isNotBlank() && !canInsert
}

/** What the "@" popup shows (SM-006); no value means hidden. */
sealed interface MentionSuggestions {
    data object Loading : MentionSuggestions

    /** The list failed for this "@" session: one error row, no rows (SM-006). */
    data object Failed : MentionSuggestions

    data class Rows(val items: List<RecipientOption>) : MentionSuggestions
}

/** SM-006 on the shared recipient list: closed when no "@query" is open or nothing matches the query; the error row while the list failed. */
fun WriteKudoFormState.mentionSuggestions(): MentionSuggestions? {
    val query = mentionQuery ?: return null
    if (mentionListFailed) return MentionSuggestions.Failed
    return when (val list = recipients) {
        is OptionsState.Loaded -> filterRecipients(list.items, query).takeIf { it.isNotEmpty() }?.let(MentionSuggestions::Rows)
        else -> MentionSuggestions.Loading
    }
}

/** One-shot effects for the route. [Sent] arrives after the form was reset. */
sealed interface WriteKudoEvent {
    /** A Người nhận or hashtag list failed: the toast shows over a hidden keyboard. */
    data object OptionsLoadFailed : WriteKudoEvent

    data object SendFailed : WriteKudoEvent

    data class Sent(val failedImages: Int) : WriteKudoEvent
}

/** The loaded option with [id], if the list is loaded. */
private fun <T> OptionsState<T>.find(match: (T) -> Boolean): T? = (this as? OptionsState.Loaded)?.items?.firstOrNull(match)

internal fun WriteKudoFormState.withRecipientPicked(id: String): WriteKudoFormState {
    val picked = recipients.find { it.id == id } ?: return this
    return copy(recipient = picked, recipientQuery = "", recipientPickerOpen = false)
}

/** Adds a loaded hashtag: never twice, never a sixth; the picker closes (E15 "Chọn xong"). */
internal fun WriteKudoFormState.withHashtagPicked(id: String): WriteKudoFormState {
    val tag = hashtagOptions.find { it.id == id }
    if (tag == null || hashtags.size >= KUDOS_HASHTAGS_MAX || hashtags.any { it.id == id }) return this
    return copy(hashtags = hashtags + tag, hashtagPickerOpen = false)
}

/** Removing the last chip touches the field (FR-320). */
internal fun WriteKudoFormState.withHashtagRemoved(id: String): WriteKudoFormState {
    val rest = hashtags.filterNot { it.id == id }
    return if (rest.size == hashtags.size) this else copy(hashtags = rest, touched = touched.withHashtagsIfEmpty(rest))
}

internal fun Set<WriteKudoField>.withHashtagsIfEmpty(chips: List<HashtagOption>) =
    if (chips.isEmpty()) this + WriteKudoField.Hashtags else this
