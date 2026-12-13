package com.thanhdnv.saa.kudos

import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val KUDOS_FEED = "kudos_feed"
private const val KUDOS_IMAGES = "kudos_images"
private val IMAGE_COLUMNS = Columns.list("position", "storage_path")

/** The one-row `kudos_feed` read by id, shared by the heart re-read and the detail read; more than one row breaks the contract. */
internal suspend fun Postgrest.readKudos(id: String): KudosRecord? {
    val records = from(KUDOS_FEED).select(FEED_COLUMNS) { filter { eq("id", id) } }.decodeKudosRecords()
    require(records.size <= 1) { "kudos_feed returned ${records.size} rows for one id" }
    return records.firstOrNull()
}

/**
 * One Kudos then its images (F005 A23, integration contract § 3): the images are read only when the Kudos exists.
 * Callers wrap this in `loadCatching`, so either read failing fails the whole detail and a 401 on either is Unauthorized.
 */
internal suspend fun Postgrest.readKudoDetail(id: String): KudoDetailData? {
    val record = readKudos(id) ?: return null
    val images = from(KUDOS_IMAGES).select(IMAGE_COLUMNS) {
        filter { eq("kudos_id", id) }
        order("position", Order.ASCENDING)
        limit(KUDO_IMAGES_MAX.toLong())
    }.decodeList<KudoImageRow>().map { it.toImage() }
    return KudoDetailData(record, images)
}

@Serializable
private data class KudoImageRow(
    val position: Int,
    @SerialName("storage_path") val storagePath: String,
) {
    /** A position outside 1..5 or a blank path is corrupt data: it fails the whole detail. */
    fun toImage(): KudoImage {
        require(position in 1..KUDO_IMAGES_MAX) { "kudos_images position $position is outside 1..$KUDO_IMAGES_MAX" }
        return KudoImage(position, requireNonBlankColumn("storage_path", storagePath))
    }
}
