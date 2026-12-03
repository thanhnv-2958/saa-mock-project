package com.thanhdnv.saa.home

import com.thanhdnv.saa.awards.AwardRecord
import com.thanhdnv.saa.awards.AwardRepository
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.LocalizedText
import com.thanhdnv.saa.event.EventRecord
import com.thanhdnv.saa.event.EventRepository
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred

/** Requests that stay in flight until the test completes them, oldest first. A cancelled request leaves the queue. */
internal class PendingLoads<T> {
    private val pending = ArrayDeque<CompletableDeferred<LoadResult<T>>>()

    var calls = 0
        private set

    val inFlight: Int get() = pending.size

    suspend fun request(): LoadResult<T> {
        calls++
        val deferred = CompletableDeferred<LoadResult<T>>()
        pending.addLast(deferred)
        try {
            return deferred.await()
        } finally {
            pending.remove(deferred)
        }
    }

    fun complete(result: LoadResult<T>) {
        pending.first().complete(result)
    }
}

internal class FakeEventRepository : EventRepository {
    val loads = PendingLoads<EventRecord>()

    override suspend fun loadEvent(): LoadResult<EventRecord> = loads.request()
}

internal class FakeAwardRepository : AwardRepository {
    val loads = PendingLoads<List<AwardRecord>>()

    override suspend fun loadAwards(): LoadResult<List<AwardRecord>> = loads.request()
}

internal val sampleEvent = EventRecord(
    startTime = Instant.parse("2026-12-25T17:00:00Z"),
    venue = LocalizedText("Âu Cơ Art Center", "Au Co Art Center", null),
    livestreamNote = LocalizedText("Tường thuật trực tiếp", null, null),
)

internal val refreshedEvent = sampleEvent.copy(startTime = Instant.parse("2026-12-26T17:00:00Z"))

internal val sampleAwards = listOf(
    AwardRecord("top_talent", LocalizedText("Top Talent", null, null), LocalizedText("Mô tả", null, null)),
    AwardRecord("mvp", LocalizedText("MVP", null, null), LocalizedText("Mô tả MVP", null, null)),
)

internal val refreshedAwards = sampleAwards.take(1)
