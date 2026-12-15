package com.thanhdnv.saa.kudos.write

import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.home.PendingLoads
import kotlinx.coroutines.CompletableDeferred

/** Every call stays in flight until the test completes it, oldest first; sends and uploads are recorded for assertions. */
internal class FakeKudosComposeRepository : KudosComposeRepository {
    val recipients = PendingLoads<List<RecipientOption>>()
    val hashtags = PendingLoads<List<HashtagOption>>()
    val sends = PendingLoads<String>()
    val sentRequests = mutableListOf<SendKudosRequest>()

    /** Upload calls as (kudosId, uris) in call order. */
    val uploadCalls = mutableListOf<Pair<String, List<String>>>()
    private val pendingUploads = ArrayDeque<CompletableDeferred<Int>>()

    override suspend fun loadRecipientOptions(): LoadResult<List<RecipientOption>> = recipients.request()

    override suspend fun loadHashtagOptions(): LoadResult<List<HashtagOption>> = hashtags.request()

    override suspend fun sendKudos(request: SendKudosRequest): LoadResult<String> {
        sentRequests += request
        return sends.request()
    }

    override suspend fun uploadImages(kudosId: String, imageUris: List<String>): Int {
        uploadCalls += kudosId to imageUris
        val deferred = CompletableDeferred<Int>()
        pendingUploads.addLast(deferred)
        try {
            return deferred.await()
        } finally {
            pendingUploads.remove(deferred)
        }
    }

    /** Answers the oldest upload with its failed-image count. */
    fun completeUpload(failed: Int) {
        pendingUploads.first().complete(failed)
    }
}
