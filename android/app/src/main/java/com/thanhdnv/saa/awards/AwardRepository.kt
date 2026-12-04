package com.thanhdnv.saa.awards

import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.LocalizedText

/**
 * One award category. [id] is the stable key (Home card key, Awards selection); [imageKey] is resolved to a bundled
 * drawable by the UI and may repeat across awards; unknown keys get a generic image. [prizes] is in `sort_order`
 * and may be empty. Home ignores [quantity], [quantityUnit] and [prizes].
 */
data class AwardRecord(
    val id: String,
    val imageKey: String,
    val name: LocalizedText,
    val description: LocalizedText,
    val quantity: Int,
    val quantityUnit: LocalizedText,
    val prizes: List<AwardPrize>,
)

/** One prize value of an award: whole VND plus the note that says what it is for ("cho giải cá nhân"). */
data class AwardPrize(val amountVnd: Long, val note: LocalizedText)

interface AwardRepository {
    /**
     * Reads all awards ordered by `sort_order`, each with its prizes ordered by `sort_order`, with the signed-in
     * user's session. An empty table is a success; an award without prizes is too (empty [AwardRecord.prizes]).
     */
    suspend fun loadAwards(): LoadResult<List<AwardRecord>>
}
