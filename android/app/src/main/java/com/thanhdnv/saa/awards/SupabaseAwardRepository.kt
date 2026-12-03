package com.thanhdnv.saa.awards

import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.loadCatching
import com.thanhdnv.saa.content.localizedTextOf
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class SupabaseAwardRepository(private val postgrest: Postgrest) : AwardRepository {
    override suspend fun loadAwards(): LoadResult<List<AwardRecord>> = loadCatching {
        postgrest.from("awards")
            .select { order("sort_order", Order.ASCENDING) }
            .decodeList<AwardRow>()
            .map { it.toRecord() }
    }
}

@Serializable
private data class AwardRow(
    @SerialName("image_key") val imageKey: String,
    @SerialName("name_vn") val nameVn: String? = null,
    @SerialName("name_en") val nameEn: String? = null,
    @SerialName("name_ja") val nameJa: String? = null,
    @SerialName("description_vn") val descriptionVn: String? = null,
    @SerialName("description_en") val descriptionEn: String? = null,
    @SerialName("description_ja") val descriptionJa: String? = null,
) {
    /** Throws when a VN text is blank: one bad row fails the whole load rather than showing a partial list. */
    fun toRecord() = AwardRecord(
        imageKey = imageKey,
        name = localizedTextOf("name", nameVn, nameEn, nameJa),
        description = localizedTextOf("description", descriptionVn, descriptionEn, descriptionJa),
    )
}
