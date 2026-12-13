package com.thanhdnv.saa.kudos

import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.result.PostgrestResult
import java.time.OffsetDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The one `kudos_feed` select list (integration contract § 3), shared by Highlight, All Kudos and the one-row re-read.
 * Never `*`: a column added to the view is not read until it is listed here. `hashtag_ids` only filters, so it is not read.
 */
internal val FEED_COLUMNS: Columns = Columns.list(
    "id", "sender_id", "receiver_id", "title", "content", "created_at",
    "sender_name", "receiver_name", "sender_department", "receiver_department",
    "sender_title_badge", "receiver_title_badge", "sender_kudos_received", "receiver_kudos_received",
    "hashtags", "hearts_count", "hearted_by_me", "sent_by_me", "is_anonymous", "anonymous_name",
)

/** Decodes `kudos_feed` rows in server order. One invalid row throws, so the whole load fails (as Awards does). */
internal fun PostgrestResult.decodeKudosRecords(): List<KudosRecord> = decodeList<KudosFeedRow>().map { it.toRecord() }

@Serializable
private data class KudosFeedRow(
    val id: String,
    @SerialName("sender_id") val senderId: String?,
    @SerialName("receiver_id") val receiverId: String,
    val title: String?,
    val content: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("sender_name") val senderName: String?,
    @SerialName("receiver_name") val receiverName: String,
    @SerialName("sender_department") val senderDepartment: String?,
    @SerialName("receiver_department") val receiverDepartment: String,
    @SerialName("sender_title_badge") val senderTitleBadge: String?,
    @SerialName("receiver_title_badge") val receiverTitleBadge: String?,
    @SerialName("sender_kudos_received") val senderKudosReceived: Int?,
    @SerialName("receiver_kudos_received") val receiverKudosReceived: Int,
    /** jsonb `[{id,name}]` ordered by name; `null` (an aggregate over no rows) reads as no hashtags. */
    val hashtags: List<HashtagRow>?,
    @SerialName("hearts_count") val heartsCount: Int,
    @SerialName("hearted_by_me") val heartedByMe: Boolean,
    @SerialName("sent_by_me") val sentByMe: Boolean,
    /** The view masks every `sender_*` column of an anonymous Kudos (F005 A23); both columns are absent in older shapes. */
    @SerialName("is_anonymous") val isAnonymous: Boolean = false,
    @SerialName("anonymous_name") val anonymousName: String? = null,
) {
    /** PostgREST sends timestamptz with an offset (`+00:00`); an unparseable one throws like a blank required text. */
    fun toRecord() = KudosRecord(
        id = requireNonBlankColumn("id", id),
        sender = sender(),
        receiver = person("receiver", receiverId, receiverName, receiverDepartment, receiverTitleBadge, receiverKudosReceived),
        title = title?.takeIf { it.isNotBlank() },
        content = requireNonBlankColumn("content", content),
        createdAt = OffsetDateTime.parse(createdAt),
        hashtags = hashtags.orEmpty().map { it.toHashtag() },
        heartsCount = requireNonNegativeColumn("hearts_count", heartsCount),
        heartedByMe = heartedByMe,
        sentByMe = sentByMe,
        anonymousName = if (isAnonymous) requireNonBlankColumn("anonymous_name", anonymousName) else null,
    )

    /**
     * An anonymous row must carry no sender column at all and a normal one all of them (defence in depth, RISK-11): a
     * masked row is never read as a broken normal row, and a row that leaks a sender name is never shown as anonymous.
     */
    private fun sender(): KudosPerson? {
        if (!isAnonymous) {
            return person("sender", senderId, senderName, senderDepartment, senderTitleBadge, senderKudosReceived)
        }
        val leaked = listOf(senderId, senderName, senderDepartment, senderTitleBadge, senderKudosReceived).any { it != null }
        require(!leaked) { "an anonymous kudos_feed row carries sender columns" }
        return null
    }
}

/** A blank badge means "no badge" (no chip), like null; the other texts are required. */
private fun person(side: String, id: String?, name: String?, department: String?, badge: String?, received: Int?) =
    KudosPerson(
        sunnerId = requireNonBlankColumn("${side}_id", id),
        name = requireNonBlankColumn("${side}_name", name),
        departmentCode = requireNonBlankColumn("${side}_department", department),
        titleBadge = badge?.takeIf { it.isNotBlank() },
        kudosReceived = requireNonNegativeColumn("${side}_kudos_received", received),
    )

/** A row of the `hashtags` table and an element of `kudos_feed.hashtags`: same shape. */
@Serializable
internal data class HashtagRow(val id: String, val name: String) {
    fun toHashtag() = Hashtag(requireNonBlankColumn("hashtag id", id), requireNonBlankColumn("hashtag name", name))
}

/** A text the server guarantees non-blank: a blank one makes the row unusable, which fails the whole load. */
internal fun requireNonBlankColumn(column: String, value: String?): String {
    require(!value.isNullOrBlank()) { "$column is blank" }
    return value
}

/** A count can never be negative: one that is means the data is corrupt, which fails the whole load. */
internal fun requireNonNegativeColumn(column: String, value: Int?): Int {
    require(value != null && value >= 0) { "$column is negative or missing" }
    return value
}
