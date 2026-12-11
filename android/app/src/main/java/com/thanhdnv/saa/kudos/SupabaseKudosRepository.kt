package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.loadCatching
import com.thanhdnv.saa.content.localizedTextOf
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Count
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.request.SelectRequestBuilder
import java.time.OffsetDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Kudos reads over the owner-rights views (integration contract § 3): explicit column lists, ordering and LIMIT inside
 * the query (never fetch-all-then-cut). Every read goes through [loadCatching]: 401 -> Unauthorized, else Failure.
 */
class SupabaseKudosRepository(private val postgrest: Postgrest) : KudosRepository {
    override suspend fun loadHighlight(filter: KudosFilter): LoadResult<List<KudosRecord>> = loadCatching {
        feed(filter) {
            order("hearts_count", Order.DESCENDING)
            order("created_at", Order.DESCENDING)
            order("id", Order.ASCENDING)
            limit(HIGHLIGHT_LIMIT)
        }
    }

    override suspend fun loadAllKudos(filter: KudosFilter): LoadResult<List<KudosRecord>> = loadCatching {
        feed(filter) {
            order("created_at", Order.DESCENDING)
            order("id", Order.ASCENDING)
            limit(ALL_KUDOS_LIMIT)
        }
    }

    override suspend fun loadAllKudosPage(after: KudosPageCursor?): LoadResult<List<KudosRecord>> = loadCatching {
        postgrest.from(KUDOS_FEED).select(FEED_COLUMNS) {
            // Never a hashtag / department filter here (BR-012). Strictly after the cursor in (created_at DESC, id ASC).
            after?.let { cursor ->
                val createdAt = cursor.createdAtParam()
                filter {
                    // Redundant with the OR below, but Postgres can only use it as the index start bound
                    // (kudos_created_at_id_idx); the OR alone is a plain Filter that scans from the top.
                    lte("created_at", createdAt)
                    or {
                        lt("created_at", createdAt)
                        and {
                            eq("created_at", createdAt)
                            gt("id", cursor.id)
                        }
                    }
                }
            }
            order("created_at", Order.DESCENDING)
            order("id", Order.ASCENDING)
            limit(ALL_KUDOS_PAGE_SIZE.toLong())
        }.decodeKudosRecords()
    }

    override suspend fun loadKudos(id: String): LoadResult<KudosRecord?> = loadCatching {
        val records = postgrest.from(KUDOS_FEED).select(FEED_COLUMNS) { filter { eq("id", id) } }.decodeKudosRecords()
        require(records.size <= 1) { "kudos_feed returned ${records.size} rows for one id" }
        records.firstOrNull()
    }

    override suspend fun loadSpotlight(): LoadResult<SpotlightData> = loadCatching {
        // HEAD with count=exact: the total arrives in Content-Range and no rows are transferred.
        val total = postgrest.from(KUDOS_FEED).select(Columns.list("id")) {
            count(Count.EXACT)
            head = true
        }.countOrNull() ?: error("kudos_feed count missing from Content-Range")
        val receivers = postgrest.from("kudos_spotlight_receivers").select(Columns.list("receiver_id", "receiver_name")) {
            order("last_kudos_at", Order.DESCENDING)
            limit(SPOTLIGHT_MAX_NAMES)
        }.decodeList<SpotlightReceiverRow>().map { it.toReceiver() }
        val latest = postgrest.from(KUDOS_FEED).select(Columns.list("created_at", "receiver_name")) {
            order("created_at", Order.DESCENDING)
            limit(1)
        }.decodeList<LatestKudosRow>().firstOrNull()?.toLatest()
        SpotlightData(requireNonNegativeColumn("kudos_feed count", Math.toIntExact(total)), receivers, latest)
    }

    override suspend fun loadStats(): LoadResult<KudosStatsData> = loadCatching {
        val rows = postgrest.from("kudos_my_stats").select(MY_STATS_COLUMNS).decodeList<MyStatsRow>()
        // The view always returns exactly one row (zeros when no sunner matches): anything else breaks the contract.
        require(rows.size == 1) { "kudos_my_stats returned ${rows.size} rows, expected exactly one" }
        val gifts = postgrest.from("kudos_recent_gifts").select(RECENT_GIFT_COLUMNS) {
            order("opened_at", Order.DESCENDING)
            limit(GIFT_LIST_LIMIT)
        }.decodeList<RecentGiftRow>().map { it.toGift() }
        KudosStatsData(rows.single().toStats(), gifts)
    }

    override suspend fun loadFilterOptions(): LoadResult<FilterOptions> = loadCatching {
        val hashtags = postgrest.from("hashtags").select(Columns.list("id", "name")) {
            order("name", Order.ASCENDING)
        }.decodeList<HashtagRow>().map { it.toHashtag() }
        val departments = postgrest.from("kudos_filter_departments").select(Columns.list("department_code")) {
            order("department_code", Order.ASCENDING)
        }.decodeList<DepartmentRow>().map { requireNonBlankColumn("department_code", it.departmentCode) }
        FilterOptions(hashtags, departments)
    }

    /** Highlight and All Kudos: same columns and filters (each only when set, combined with AND); [query] orders and limits. */
    private suspend fun feed(kudosFilter: KudosFilter, query: SelectRequestBuilder.() -> Unit): List<KudosRecord> =
        postgrest.from(KUDOS_FEED).select(FEED_COLUMNS) {
            filter {
                kudosFilter.hashtagId?.let { cs("hashtag_ids", listOf(it)) }
                kudosFilter.department?.let { eq("receiver_department", it) }
            }
            query()
        }.decodeKudosRecords()

    private companion object {
        const val KUDOS_FEED = "kudos_feed"
        const val HIGHLIGHT_LIMIT = 5L
        const val ALL_KUDOS_LIMIT = 3L
        const val SPOTLIGHT_MAX_NAMES = 100L
        const val GIFT_LIST_LIMIT = 10L
        val MY_STATS_COLUMNS = Columns.list(
            "kudos_received", "kudos_sent", "hearts_received", "boxes_opened", "boxes_unopened", "is_special_day",
        )
        val RECENT_GIFT_COLUMNS = Columns.list("opened_at", "gift_name_vn", "gift_name_en", "gift_name_ja", "sunner_name")
    }
}

@Serializable
private data class SpotlightReceiverRow(
    @SerialName("receiver_id") val receiverId: String,
    @SerialName("receiver_name") val receiverName: String,
) {
    fun toReceiver() = SpotlightReceiver(
        id = requireNonBlankColumn("receiver_id", receiverId),
        name = requireNonBlankColumn("receiver_name", receiverName),
    )
}

@Serializable
private data class LatestKudosRow(
    @SerialName("created_at") val createdAt: String,
    @SerialName("receiver_name") val receiverName: String,
) {
    fun toLatest() = LatestKudos(OffsetDateTime.parse(createdAt), requireNonBlankColumn("receiver_name", receiverName))
}

@Serializable
private data class MyStatsRow(
    @SerialName("kudos_received") val kudosReceived: Int,
    @SerialName("kudos_sent") val kudosSent: Int,
    @SerialName("hearts_received") val heartsReceived: Int,
    @SerialName("boxes_opened") val boxesOpened: Int,
    @SerialName("boxes_unopened") val boxesUnopened: Int,
    @SerialName("is_special_day") val isSpecialDay: Boolean,
) {
    fun toStats() = MyKudosStats(
        kudosReceived = requireNonNegativeColumn("kudos_received", kudosReceived),
        kudosSent = requireNonNegativeColumn("kudos_sent", kudosSent),
        heartsReceived = requireNonNegativeColumn("hearts_received", heartsReceived),
        boxesOpened = requireNonNegativeColumn("boxes_opened", boxesOpened),
        boxesUnopened = requireNonNegativeColumn("boxes_unopened", boxesUnopened),
        isSpecialDay = isSpecialDay,
    )
}

@Serializable
private data class RecentGiftRow(
    @SerialName("opened_at") val openedAt: String,
    @SerialName("gift_name_vn") val giftNameVn: String?,
    @SerialName("gift_name_en") val giftNameEn: String?,
    @SerialName("gift_name_ja") val giftNameJa: String?,
    @SerialName("sunner_name") val sunnerName: String,
) {
    /** Throws when the VN gift name is blank (the [localizedTextOf] rule): the whole stats block fails. */
    fun toGift() = RecentGift(
        openedAt = OffsetDateTime.parse(openedAt),
        sunnerName = requireNonBlankColumn("sunner_name", sunnerName),
        giftName = localizedTextOf("gift_name", giftNameVn, giftNameEn, giftNameJa),
    )
}

@Serializable
private data class DepartmentRow(@SerialName("department_code") val departmentCode: String)
