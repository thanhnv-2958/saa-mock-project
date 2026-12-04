package com.thanhdnv.saa.awards

import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.loadCatching
import com.thanhdnv.saa.content.localizedTextOf
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class SupabaseAwardRepository(private val postgrest: Postgrest) : AwardRepository {
    override suspend fun loadAwards(): LoadResult<List<AwardRecord>> = loadCatching {
        postgrest.from("awards")
            .select(Columns.raw("*, award_prizes(*)")) {
                order("sort_order", Order.ASCENDING)
                order("sort_order", Order.ASCENDING, referencedTable = "award_prizes")
            }
            .decodeList<AwardRow>()
            .map { it.toRecord() }
    }
}

@Serializable
private data class AwardRow(
    val id: String,
    @SerialName("image_key") val imageKey: String,
    @SerialName("name_vn") val nameVn: String? = null,
    @SerialName("name_en") val nameEn: String? = null,
    @SerialName("name_ja") val nameJa: String? = null,
    @SerialName("description_vn") val descriptionVn: String? = null,
    @SerialName("description_en") val descriptionEn: String? = null,
    @SerialName("description_ja") val descriptionJa: String? = null,
    val quantity: Int,
    @SerialName("quantity_unit_vn") val quantityUnitVn: String? = null,
    @SerialName("quantity_unit_en") val quantityUnitEn: String? = null,
    @SerialName("quantity_unit_ja") val quantityUnitJa: String? = null,
    @SerialName("award_prizes") val prizes: List<PrizeRow>,
) {
    /** Throws when a VN text is blank: one bad row fails the whole load rather than showing a partial list. */
    fun toRecord() = AwardRecord(
        id = id,
        imageKey = imageKey,
        name = localizedTextOf("name", nameVn, nameEn, nameJa),
        description = localizedTextOf("description", descriptionVn, descriptionEn, descriptionJa),
        quantity = quantity,
        quantityUnit = localizedTextOf("quantity_unit", quantityUnitVn, quantityUnitEn, quantityUnitJa),
        prizes = prizes.map { it.toPrize() },
    )
}

@Serializable
private data class PrizeRow(
    @SerialName("amount_vnd") val amountVnd: Long,
    @SerialName("note_vn") val noteVn: String? = null,
    @SerialName("note_en") val noteEn: String? = null,
    @SerialName("note_ja") val noteJa: String? = null,
) {
    /** Throws when [noteVn] is blank, like an award text: the whole load fails. */
    fun toPrize() = AwardPrize(amountVnd, localizedTextOf("note", noteVn, noteEn, noteJa))
}
