package com.thanhdnv.saa.kudos.write

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update

/** Runs [change] on the form unless it is sending: every input goes through here (BR-026, FR-421). */
internal fun MutableStateFlow<WriteKudoFormState>.editWhileEditing(change: WriteKudoFormState.() -> WriteKudoFormState) =
    update { if (it.phase == WriteKudoPhase.Editing) it.change() else it }

/**
 * What the rich-text editor asks of the form, split out of [WriteKudoViewModel] (F007 A15, A16): the "@" suggestion
 * list (SM-006) and the Link dialog (DEC-022). The editor owns the text and the selection; this only holds the popup
 * and dialog state and tells the route what to insert. [loadRecipients] is the VM's one shared recipient load, a no-op
 * unless the list was never loaded, so the "@" list and the Người nhận picker never load twice.
 */
internal class WriteKudoEditorAssist(
    private val state: MutableStateFlow<WriteKudoFormState>,
    private val loadRecipients: () -> Unit,
) {
    /** The editor's last report: the "@query" at its caret, null when there is none. */
    private var editorQuery: String? = null

    /**
     * The "@query" at the caret, or null when there is none: opens (Idle -> load), narrows or closes the list. A session that saw
     * the list fail keeps its popup on the error row and does not reload per keystroke; a bare "@", or a query after none (the
     * caret came back to one), starts a new session and retries (popup error review).
     */
    fun onMentionQueryChange(query: String?) {
        val freshSession = query.isNullOrEmpty() || editorQuery == null
        editorQuery = query
        val current = state.value
        val keepFailure = !freshSession && current.mentionListFailed && current.mentionQuery != null
        state.editWhileEditing { copy(mentionQuery = query, mentionListFailed = keepFailure) }
        if (query != null && !keepFailure && state.value.phase == WriteKudoPhase.Editing) loadRecipients()
    }

    /**
     * The shared list failed ([form] as it was): the toast only for the open Người nhận picker. An "@" session shows the error in
     * its popup, and a load whose "@" query already ended stays silent so the typing is not cut by a toast (review D1).
     */
    fun recipientsFailedEvent(form: WriteKudoFormState): WriteKudoEvent? =
        if (form.recipientPickerOpen) WriteKudoEvent.OptionsLoadFailed else null

    /** The row tapped: the loaded Sunner for the editor to insert, and the list closes. Null if closed, unknown or sending. */
    fun onMentionPicked(id: String): RecipientOption? {
        val form = state.value
        if (form.phase != WriteKudoPhase.Editing || form.mentionQuery == null) return null
        val picked = (form.recipients as? OptionsState.Loaded)?.items?.firstOrNull { it.id == id } ?: return null
        state.editWhileEditing { copy(mentionQuery = null) }
        return picked
    }

    fun onLinkTap() = state.editWhileEditing { copy(linkDialog = LinkDialogState(), mentionQuery = null) }

    fun onLinkUrlChange(url: String) = state.editWhileEditing { linkDialog?.let { copy(linkDialog = it.copy(url = url)) } ?: this }

    fun onLinkDismiss() = state.editWhileEditing { copy(linkDialog = null) }

    /** The trimmed address for the editor to insert, and the dialog closes; null (dialog stays) if it is not an allowed address. */
    fun onLinkConfirm(): String? {
        val before = state.getAndUpdate { form ->
            if (form.phase == WriteKudoPhase.Editing && form.linkDialog?.canInsert == true) form.copy(linkDialog = null) else form
        }
        return before.linkDialog?.takeIf { before.phase == WriteKudoPhase.Editing && it.canInsert }?.url?.trim()
    }
}

private fun WriteKudoFormState.keepsMentionOnRecipientsFailure() = !recipientPickerOpen && mentionQuery != null

/** The shared recipient load failed: the Người nhận picker closes; an open "@" query stays, flagged so its popup shows the error row. */
internal fun WriteKudoFormState.withRecipientLoadFailed(): WriteKudoFormState =
    if (keepsMentionOnRecipientsFailure()) copy(mentionListFailed = true) else copy(recipientPickerOpen = false, recipientQuery = "", mentionQuery = null)
