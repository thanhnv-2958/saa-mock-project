package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.content.LoadResult

/**
 * Reads of the Kudos screen, each with the signed-in user's session, through the owner-rights views only
 * (integration contract § 3). Like Home and Awards: 401 -> [LoadResult.Unauthorized], any other error or invalid row
 * -> [LoadResult.Failure]. Callers gate on `awaitSessionReady` first; empty results are a success.
 */
interface KudosRepository {
    /** Up to 5 Kudos by people who hearted them, then newest, then id; [filter] applies (AND). */
    suspend fun loadHighlight(filter: KudosFilter): LoadResult<List<KudosRecord>>

    /** The 3 newest Kudos (ties by id); [filter] applies (AND). */
    suspend fun loadAllKudos(filter: KudosFilter): LoadResult<List<KudosRecord>>

    /** One Kudos by id, re-read after a heart write; `Success(null)` when it no longer exists. */
    suspend fun loadKudos(id: String): LoadResult<KudosRecord?>

    /** Total, receiver names and newest Kudos; any of the three reads failing fails the whole block. */
    suspend fun loadSpotlight(): LoadResult<SpotlightData>

    /** The caller's stats row (always exactly one) plus the 10 most recently opened gift boxes. */
    suspend fun loadStats(): LoadResult<KudosStatsData>

    /** Hashtags by name and receiver department codes, for the two filter dropdowns. */
    suspend fun loadFilterOptions(): LoadResult<FilterOptions>
}
