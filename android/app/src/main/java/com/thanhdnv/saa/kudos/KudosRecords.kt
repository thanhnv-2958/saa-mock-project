package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.content.LocalizedText
import java.time.OffsetDateTime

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
 */
data class KudosRecord(
    val id: String,
    val sender: KudosPerson,
    val receiver: KudosPerson,
    val title: String?,
    val content: String,
    val createdAt: OffsetDateTime,
    val hashtags: List<Hashtag>,
    val heartsCount: Int,
    val heartedByMe: Boolean,
    val sentByMe: Boolean,
)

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
