package com.thanhdnv.saa.ui.shell

import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.kudos.write.HashtagOption
import com.thanhdnv.saa.kudos.write.KudosComposeRepository
import com.thanhdnv.saa.kudos.write.RecipientOption
import com.thanhdnv.saa.kudos.write.SendKudosRequest
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred

/** Sunner ids are uuid like the database's: the Markdown codec keeps a mention only for a uuid id (BR-034). */
internal const val RECIPIENT_1 = "3f2b8c1e-9a4d-4e6b-8c2f-1a2b3c4d5e61"
internal const val RECIPIENT_2 = "3f2b8c1e-9a4d-4e6b-8c2f-1a2b3c4d5e62"

/**
 * The Write Kudo form's backend for the instrumented shell tests: answers at once from [recipients] and [hashtags], and
 * every send with [sendResult] (a success returns the request's Kudos id) and [failedImages]; while [sendGate] is set a
 * send waits for it. Requests are recorded and every call is counted in [calls].
 * Not the JVM fake (a different source set): that one holds every call until a test answers it.
 */
internal class FakeKudosComposeRepository : KudosComposeRepository {
    @Volatile var recipients: LoadResult<List<RecipientOption>> = LoadResult.Success(
        listOf(RecipientOption(RECIPIENT_1, "Dương Huỳnh Xuân Nhật", "CEVC1"), RecipientOption(RECIPIENT_2, "Nguyễn Văn Đức", "CEVC2")),
    )
    @Volatile var hashtags: LoadResult<List<HashtagOption>> = LoadResult.Success(
        listOf(HashtagOption("h1", "BE OPTIMISTIC"), HashtagOption("h2", "WASSHOI")),
    )

    /** Null: succeed with the request's id. */
    @Volatile var sendResult: LoadResult<String>? = null
    @Volatile var failedImages = 0
    @Volatile var sendGate: CompletableDeferred<Unit>? = null

    val calls = AtomicInteger()

    val sentRequests = mutableListOf<SendKudosRequest>()
    val uploadCalls = mutableListOf<Pair<String, List<String>>>()

    override suspend fun loadRecipientOptions() = recipients.also { calls.incrementAndGet() }

    override suspend fun loadHashtagOptions() = hashtags.also { calls.incrementAndGet() }

    override suspend fun sendKudos(request: SendKudosRequest): LoadResult<String> {
        calls.incrementAndGet()
        sentRequests += request
        sendGate?.await()
        return sendResult ?: LoadResult.Success(request.kudosId)
    }

    override suspend fun uploadImages(kudosId: String, imageUris: List<String>): Int {
        calls.incrementAndGet()
        uploadCalls += kudosId to imageUris
        return failedImages
    }
}
