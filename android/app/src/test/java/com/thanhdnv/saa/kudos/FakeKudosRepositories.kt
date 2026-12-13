package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.LocalizedText
import com.thanhdnv.saa.home.PendingLoads
import java.time.OffsetDateTime
import kotlinx.coroutines.CompletableDeferred

/** Every read stays in flight until the test completes it ([PendingLoads]); filters, page cursors and ids are recorded per call. */
internal class FakeKudosRepository : KudosRepository {
    val highlight = PendingLoads<List<KudosRecord>>()
    val allKudos = PendingLoads<List<KudosRecord>>()
    val allKudosPages = PendingLoads<List<KudosRecord>>()
    val oneKudos = PendingLoads<KudosRecord?>()
    val kudoDetail = PendingLoads<KudoDetailData?>()
    val spotlight = PendingLoads<SpotlightData>()
    val stats = PendingLoads<KudosStatsData>()
    val filterOptions = PendingLoads<FilterOptions>()
    val highlightFilters = mutableListOf<KudosFilter>()
    val allKudosFilters = mutableListOf<KudosFilter>()
    val allKudosPageCursors = mutableListOf<KudosPageCursor?>()
    val reReadIds = mutableListOf<String>()
    val kudoDetailIds = mutableListOf<String>()

    override suspend fun loadHighlight(filter: KudosFilter): LoadResult<List<KudosRecord>> {
        highlightFilters += filter
        return highlight.request()
    }

    override suspend fun loadAllKudos(filter: KudosFilter): LoadResult<List<KudosRecord>> {
        allKudosFilters += filter
        return allKudos.request()
    }

    override suspend fun loadAllKudosPage(after: KudosPageCursor?): LoadResult<List<KudosRecord>> {
        allKudosPageCursors += after
        return allKudosPages.request()
    }

    override suspend fun loadKudos(id: String): LoadResult<KudosRecord?> {
        reReadIds += id
        return oneKudos.request()
    }

    override suspend fun loadKudoDetail(id: String): LoadResult<KudoDetailData?> {
        kudoDetailIds += id
        return kudoDetail.request()
    }

    override suspend fun loadSpotlight(): LoadResult<SpotlightData> = spotlight.request()

    override suspend fun loadStats(): LoadResult<KudosStatsData> = stats.request()

    override suspend fun loadFilterOptions(): LoadResult<FilterOptions> = filterOptions.request()
}

/** Heart writes that stay in flight until the test completes them, oldest first; a cancelled write leaves the queue. */
internal class PendingHeartWrites {
    private val pending = ArrayDeque<CompletableDeferred<HeartWriteResult>>()

    /** Kudos ids in call order. */
    val kudosIds = mutableListOf<String>()

    val inFlight: Int get() = pending.size

    suspend fun request(kudosId: String): HeartWriteResult {
        kudosIds += kudosId
        val deferred = CompletableDeferred<HeartWriteResult>()
        pending.addLast(deferred)
        try {
            return deferred.await()
        } finally {
            pending.remove(deferred)
        }
    }

    fun complete(result: HeartWriteResult) {
        pending.first().complete(result)
    }
}

internal class FakeKudosHeartRepository : KudosHeartRepository {
    val adds = PendingHeartWrites()
    val removes = PendingHeartWrites()

    override suspend fun add(kudosId: String): HeartWriteResult = adds.request(kudosId)

    override suspend fun remove(kudosId: String): HeartWriteResult = removes.request(kudosId)
}

internal val sampleKudosTime: OffsetDateTime = OffsetDateTime.parse("2026-12-09T08:30:00+07:00")

internal fun sampleKudosRecord(
    id: String = "kudos-1",
    heartsCount: Int = 3,
    heartedByMe: Boolean = false,
    sentByMe: Boolean = false,
    createdAt: OffsetDateTime = sampleKudosTime,
) = KudosRecord(
    id = id,
    sender = KudosPerson("sunner-a", "Nguyễn Văn A", "CECV10", "Legend Hero", 12),
    receiver = KudosPerson("sunner-b", "Trần Thị B", "CEVC1", null, 50),
    title = "Cảm ơn",
    content = "Cảm ơn bạn đã hỗ trợ dự án.",
    createdAt = createdAt,
    hashtags = listOf(Hashtag("hashtag-1", "Dedicated")),
    heartsCount = heartsCount,
    heartedByMe = heartedByMe,
    sentByMe = sentByMe,
)

/** An anonymous Kudos (F005 A23): no sender, a free name; [sentByMe] when the signed-in user wrote it. */
internal fun sampleAnonymousKudosRecord(id: String = "kudos-1", sentByMe: Boolean = false) =
    sampleKudosRecord(id = id, sentByMe = sentByMe).copy(sender = null, anonymousName = "Một người bạn")

/** The detail read of [record] with [imageCount] images at positions 1..n. */
internal fun sampleKudoDetail(record: KudosRecord = sampleKudosRecord(), imageCount: Int = 2) = KudoDetailData(
    record = record,
    images = List(imageCount) { KudoImage(it + 1, "${record.id}/${it + 1}.jpg") },
)

internal val sampleSpotlight = SpotlightData(
    total = 2,
    receivers = listOf(SpotlightReceiver("sunner-b", "Trần Thị B")),
    latest = LatestKudos(sampleKudosTime, "Trần Thị B"),
)

internal val sampleKudosStats = KudosStatsData(
    stats = MyKudosStats(12, 3, 9, 2, 1, isSpecialDay = false),
    gifts = listOf(RecentGift(sampleKudosTime, "Lê C", LocalizedText("Áo thun", "T-shirt", null))),
)

internal val sampleFilterOptions = FilterOptions(listOf(Hashtag("hashtag-1", "Dedicated")), listOf("CECV10", "CEVC1"))
