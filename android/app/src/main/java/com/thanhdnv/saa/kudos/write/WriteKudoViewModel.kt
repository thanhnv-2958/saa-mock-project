package com.thanhdnv.saa.kudos.write

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.thanhdnv.saa.SaaApplication
import com.thanhdnv.saa.auth.AuthRepository
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.kudos.KUDO_IMAGES_MAX
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * State of the Write Kudo form (F007 A2-A6, A10, SM-005). Activity-scoped like `KudosViewModel`: the send runs in
 * [viewModelScope], so rotation never cancels it (FR-420). While [isSending] every input and [reset] are ignored
 * (BR-026, FR-421). A failed send keeps the form and its Kudos id, so a resend is the same Kudos (BR-029, BR-030); a
 * resend after an unseen success drops edits made since (RISK-01, accepted in D011). A 401 asks the session check: a
 * confirmed rejection returns silently to editing for the F001 dialog, else it is an ordinary failure. `SignedOut`
 * cancels everything and starts an empty form; `Rejected` keeps the form behind the dialog. Typing in the recipient
 * picker only filters: the chosen recipient stays until another one is picked. The "@" list and Link dialog: [WriteKudoEditorAssist].
 */
class WriteKudoViewModel(
    private val authRepository: AuthRepository,
    composeRepository: KudosComposeRepository,
) : ViewModel() {
    private val sender = WriteKudoSender(authRepository, composeRepository)
    private val _state = MutableStateFlow(WriteKudoFormState())
    private val assist = WriteKudoEditorAssist(_state, ::loadRecipients)
    val state: StateFlow<WriteKudoFormState> = _state.asStateFlow()

    // One-shot: each event reaches one collector once; buffered while no route collects.
    private val eventChannel = Channel<WriteKudoEvent>(Channel.BUFFERED)
    val events: Flow<WriteKudoEvent> = eventChannel.receiveAsFlow()

    val isSending: Boolean get() = _state.value.phase != WriteKudoPhase.Editing

    private val loadJobs = mutableListOf<Job>()
    private var sendJob: Job? = null

    init {
        viewModelScope.launch {
            authRepository.sessionState.collect {
                if (it is AuthSessionState.SignedOut) onSignedOut()
            }
        }
    }

    fun onRecipientFieldTap() {
        if (isSending) return
        edit { copy(recipientPickerOpen = true, hashtagPickerOpen = false, mentionQuery = null) }
        loadRecipients()
    }

    fun onRecipientQueryChange(query: String) = edit { copy(recipientQuery = query) }

    fun onRecipientPicked(id: String) = edit { withRecipientPicked(id) }

    fun onRecipientPickerDismiss() = edit {
        if (!recipientPickerOpen) this else copy(recipientPickerOpen = false, recipientQuery = "", touched = touched + WriteKudoField.Recipient)
    }

    fun onTitleChange(value: String) = edit { copy(title = value) }
    fun onContentChange(value: String) = edit { copy(content = value, contentUnreadable = false) }
    fun onContentUnreadable() = edit { copy(contentUnreadable = true) }
    fun onNicknameChange(value: String) = edit { copy(nickname = value) }
    fun onAnonymousChange(on: Boolean) = edit { copy(isAnonymous = on) }

    /** Focus left Title, Content or Nickname: its errors may show from now on (FR-320). */
    fun onFieldBlur(field: WriteKudoField) = edit { copy(touched = touched + field) }

    fun onMentionQueryChange(query: String?) = assist.onMentionQueryChange(query)
    fun onMentionPicked(id: String) = assist.onMentionPicked(id)
    fun onLinkTap() = assist.onLinkTap()
    fun onLinkUrlChange(url: String) = assist.onLinkUrlChange(url)
    fun onLinkConfirm() = assist.onLinkConfirm()
    fun onLinkDismiss() = assist.onLinkDismiss()

    fun onAddHashtagTap() {
        if (isSending || _state.value.hashtags.size >= KUDOS_HASHTAGS_MAX) return
        edit { copy(hashtagPickerOpen = true, recipientPickerOpen = false, mentionQuery = null) }
        loadOptions(
            current = { it.hashtagOptions },
            withOptions = { copy(hashtagOptions = it) },
            closePicker = { copy(hashtagPickerOpen = false) },
            fetch = sender::hashtags,
        )
    }

    fun onHashtagPicked(id: String) = edit { withHashtagPicked(id) }

    fun onHashtagPickerDismiss() = edit {
        if (!hashtagPickerOpen) this else copy(hashtagPickerOpen = false, touched = touched.withHashtagsIfEmpty(hashtags))
    }

    fun onRemoveHashtag(id: String) = edit { withHashtagRemoved(id) }

    /** The Photo Picker answered: appended in order, at most [KUDO_IMAGES_MAX] kept (BR-027). */
    fun onImagesPicked(uris: List<String>) = edit { copy(imageUris = (imageUris + uris).take(KUDO_IMAGES_MAX)) }

    fun onRemoveImage(index: Int) = edit {
        if (index !in imageUris.indices) this else copy(imageUris = imageUris.filterIndexed { i, _ -> i != index })
    }

    /** One atomic Editing -> SendingKudo step: a second tap finds SendingKudo and returns (BR-026). Unreadable content: SendFailed (W6). */
    fun onSend() {
        val toSend = _state.getAndUpdate {
            if (it.canStartSend()) it.copy(phase = WriteKudoPhase.SendingKudo, recipientPickerOpen = false, hashtagPickerOpen = false, mentionQuery = null) else it
        }
        if (toSend.phase == WriteKudoPhase.Editing && toSend.contentUnreadable) eventChannel.trySend(WriteKudoEvent.SendFailed)
        if (!toSend.canStartSend()) return
        sendJob = viewModelScope.launch {
            val outcome = sender.send(toSend) { _state.update { it.copy(phase = WriteKudoPhase.UploadingImages) } }
            when (outcome) {
                is WriteKudoSendOutcome.Sent -> {
                    resetForm()
                    eventChannel.trySend(WriteKudoEvent.Sent(outcome.failedImages))
                }
                WriteKudoSendOutcome.Failed -> {
                    backToEditing()
                    eventChannel.trySend(WriteKudoEvent.SendFailed)
                }
                WriteKudoSendOutcome.SessionRejected -> backToEditing()
            }
        }
    }

    /** A fresh form with a new Kudos id: entering or leaving the screen. Ignored while sending. */
    fun reset() {
        if (!isSending) resetForm()
    }

    private fun edit(change: WriteKudoFormState.() -> WriteKudoFormState) = _state.editWhileEditing(change)

    private fun WriteKudoFormState.canStartSend() = phase == WriteKudoPhase.Editing && !contentUnreadable && validateWriteKudo(this).canSend

    /** The one recipient load, shared by the Người nhận picker and the "@" list; a failure closes both. */
    private fun loadRecipients(): Unit = loadOptions(
        current = { it.recipients },
        withOptions = { copy(recipients = it) },
        closePicker = { withRecipientLoadFailed() },
        fetch = sender::recipients,
        failedEvent = assist::recipientsFailedEvent,
    )

    /** First open: Idle -> Loading -> Loaded. A failure goes back to Idle and closes the picker, so the next open retries. */
    private fun <T> loadOptions(
        current: (WriteKudoFormState) -> OptionsState<T>,
        withOptions: WriteKudoFormState.(OptionsState<T>) -> WriteKudoFormState,
        closePicker: WriteKudoFormState.() -> WriteKudoFormState,
        fetch: suspend () -> WriteKudoRemote<List<T>>,
        failedEvent: (WriteKudoFormState) -> WriteKudoEvent? = { WriteKudoEvent.OptionsLoadFailed },
    ) {
        if (current(_state.value) !is OptionsState.Idle) return
        _state.update { it.withOptions(OptionsState.Loading) }
        loadJobs.removeAll { it.isCompleted }
        loadJobs += viewModelScope.launch {
            val result = fetch()
            if (result is WriteKudoRemote.Ok) {
                _state.update { it.withOptions(OptionsState.Loaded(result.value)) }
            } else {
                val before = _state.getAndUpdate { it.withOptions(OptionsState.Idle).closePicker() }
                if (result is WriteKudoRemote.Failed) failedEvent(before)?.let(eventChannel::trySend)
            }
        }
    }

    private fun backToEditing() = _state.update { it.copy(phase = WriteKudoPhase.Editing) }

    private fun resetForm() {
        loadJobs.forEach { it.cancel() }
        loadJobs.clear()
        _state.value = WriteKudoFormState()
    }

    private fun onSignedOut() {
        sendJob?.cancel()
        resetForm()
        // An event the previous session never showed must not pop up in the next one.
        generateSequence { eventChannel.tryReceive().getOrNull() }.count()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SaaApplication).container
                WriteKudoViewModel(container.authRepository, container.kudosComposeRepository)
            }
        }
    }
}
