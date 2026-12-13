package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.content.LocalizedText
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Sender or receiver of a Kudos as the `kudos_feed` view exposes them: never an email or an auth user id.
 * [titleBadge] is null when the sunner has none (the UI hides the chip); [kudosReceived] feeds the star count.
 */
data class KudosPerson(
    val sunnerId: String,
    val name: String,
    val departmentCode: String,
    val titleBadge: String?,
    val kudosReceived: Int,
)

/** A hashtag; [name] is stored without "#". */
data class Hashtag(val id: String, val name: String)

/**
 * One Kudos card. [heartsCount] is the number of people who hearted it (not the weighted sum, F005 BR-001);
 * [heartedByMe] and [sentByMe] are computed by the server for the signed-in caller. [hashtags] may be empty.
 * An anonymous Kudos (F005 A23, FR-290) has no [sender] (the server masks every sender column): [anonymousName] is the
 * pseudonym the sender typed. The decode keeps `anonymous <=> sender == null` (non-blank name), so the two never disagree.
 */
data class KudosRecord(
    val id: String,
    val sender: KudosPerson?,
    val receiver: KudosPerson,
    val title: String?,
    val content: String,
    val createdAt: OffsetDateTime,
    val hashtags: List<Hashtag>,
    val heartsCount: Int,
    val heartedByMe: Boolean,
    val sentByMe: Boolean,
    val anonymousName: String? = null,
) {
    val isAnonymous: Boolean get() = sender == null
}

/** A Kudos carries 0..5 images (F005 FR-280); the Storage object path of image n is `<kudos_id>/<n>.<ext>`. */
const val KUDO_IMAGES_MAX = 5

/** [position] is 1-based (1..[KUDO_IMAGES_MAX]); [storagePath] is the object path inside the `kudos-images` bucket. */
data class KudoImage(val position: Int, val storagePath: String)

/** One Kudos for the detail screen: the card record and its images in position order (F005 A23). */
data class KudoDetailData(val record: KudosRecord, val images: List<KudoImage>)

/** Position of the last Kudos of a page in the (created_at DESC, id ASC) order: the next page starts strictly after it. */
data class KudosPageCursor(val createdAt: OffsetDateTime, val id: String)

private val CURSOR_TIME_FORMAT = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss.SSSSSS'Z'")

/**
 * The cursor time as the query value: UTC `Z` (a `+00:00` offset would travel as a space) and always 6 fraction digits,
 * the precision Postgres stores, so `eq` on the seam matches the row exactly (RISK-09).
 */
internal fun KudosPageCursor.createdAtParam(): String = CURSOR_TIME_FORMAT.format(createdAt.withOffsetSameInstant(ZoneOffset.UTC))

/** Spotlight board, never filtered: total Kudos, the 100 most recent distinct receivers, and the newest Kudos. */
data class SpotlightData(val total: Int, val receivers: List<SpotlightReceiver>, val latest: LatestKudos?)

/** [id] is the receiver's sunner id. */
data class SpotlightReceiver(val id: String, val name: String)

data class LatestKudos(val createdAt: OffsetDateTime, val receiverName: String)

/** The caller's own numbers; all zero when the account matches no sunner (F005 BR-006). */
data class MyKudosStats(
    val kudosReceived: Int,
    val kudosSent: Int,
    val heartsReceived: Int,
    val boxesOpened: Int,
    val boxesUnopened: Int,
    val isSpecialDay: Boolean,
)

data class RecentGift(val openedAt: OffsetDateTime, val sunnerName: String, val giftName: LocalizedText)

data class KudosStatsData(val stats: MyKudosStats, val gifts: List<RecentGift>)

/** [departments] are department codes, distinct and sorted by the server. */
data class FilterOptions(val hashtags: List<Hashtag>, val departments: List<String>)
