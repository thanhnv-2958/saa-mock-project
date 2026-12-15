package com.thanhdnv.saa.kudos.write

import com.thanhdnv.saa.auth.AuthRepository
import com.thanhdnv.saa.auth.isSessionRejected
import com.thanhdnv.saa.content.LoadResult
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

/** What a guarded backend call came to; [SessionRejected] means the F001 dialog owns the screen (no toast). */
internal sealed interface WriteKudoRemote<out T> {
    data class Ok<T>(val value: T) : WriteKudoRemote<T>

    data object Failed : WriteKudoRemote<Nothing>

    data object SessionRejected : WriteKudoRemote<Nothing>
}

internal sealed interface WriteKudoSendOutcome {
    data class Sent(val failedImages: Int) : WriteKudoSendOutcome

    data object Failed : WriteKudoSendOutcome

    data object SessionRejected : WriteKudoSendOutcome
}

/**
 * The backend side of the Write Kudo form, called only by [WriteKudoViewModel]: every call waits for a ready session
 * first, and a 401 asks the session check (F001 DEC-011) so only a confirmed rejection stays silent.
 */
internal class WriteKudoSender(
    private val auth: AuthRepository,
    private val repository: KudosComposeRepository,
    private val imagePhaseTimeoutMs: Long = IMAGE_PHASE_TIMEOUT_MS,
) {
    suspend fun recipients() = guarded(repository::loadRecipientOptions)

    suspend fun hashtags() = guarded(repository::loadHashtagOptions)

    /**
     * SM-005 from `SendingKudo` on: send the Kudos, then upload its images ([onUploadingImages] runs between the two).
     * The request is built from [form], trimmed, with the form's Kudos id so a resend is idempotent (BR-030).
     */
    suspend fun send(form: WriteKudoFormState, onUploadingImages: () -> Unit): WriteKudoSendOutcome {
        val recipient = form.recipient ?: return WriteKudoSendOutcome.Failed
        val request = SendKudosRequest(
            kudosId = form.kudosId,
            receiverId = recipient.id,
            title = form.title.trim(),
            content = form.content.trim(),
            hashtagIds = form.hashtags.map { it.id },
            isAnonymous = form.isAnonymous,
            anonymousName = form.nickname.trim().takeIf { form.isAnonymous },
        )
        val sent = guarded { repository.sendKudos(request) }
        if (sent is WriteKudoRemote.SessionRejected) return WriteKudoSendOutcome.SessionRejected
        if (sent !is WriteKudoRemote.Ok) return WriteKudoSendOutcome.Failed
        if (form.imageUris.isEmpty()) return WriteKudoSendOutcome.Sent(0)
        onUploadingImages()
        // uploadImages never throws but cancellation; a defect there must not undo a Kudos that is already sent. The whole
        // phase is bounded: the form is locked meanwhile, and what has not finished by then counts as failed (the images
        // are only recorded at the end, so none of them is referenced yet).
        val failed = try {
            withTimeoutOrNull(imagePhaseTimeoutMs) { repository.uploadImages(sent.value, form.imageUris) }
                ?: form.imageUris.size
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            form.imageUris.size
        }
        return WriteKudoSendOutcome.Sent(failed)
    }

    private suspend fun <T> guarded(call: suspend () -> LoadResult<T>): WriteKudoRemote<T> {
        if (!auth.awaitSessionReady()) return WriteKudoRemote.Failed
        val result = try {
            call()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            LoadResult.Failure
        }
        return when (result) {
            is LoadResult.Success -> WriteKudoRemote.Ok(result.value)
            LoadResult.Failure -> WriteKudoRemote.Failed
            LoadResult.Unauthorized ->
                if (auth.isSessionRejected()) WriteKudoRemote.SessionRejected else WriteKudoRemote.Failed
        }
    }

    private companion object {
        const val IMAGE_PHASE_TIMEOUT_MS = 60_000L
    }
}
