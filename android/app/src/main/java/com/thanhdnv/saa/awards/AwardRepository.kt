package com.thanhdnv.saa.awards

import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.LocalizedText

/** One award category. [imageKey] is resolved to a bundled drawable by the UI; unknown keys get a generic image. */
data class AwardRecord(val imageKey: String, val name: LocalizedText, val description: LocalizedText)

interface AwardRepository {
    /** Reads all awards ordered by `sort_order` with the signed-in user's session. An empty table is a success. */
    suspend fun loadAwards(): LoadResult<List<AwardRecord>>
}
