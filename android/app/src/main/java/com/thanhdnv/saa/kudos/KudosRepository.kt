package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.content.LoadResult

/** BR-012: the All Kudos screen pages 10 Kudos at a time. */
const val ALL_KUDOS_PAGE_SIZE = 10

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

    /**
     * Up to [ALL_KUDOS_PAGE_SIZE] Kudos for the All Kudos screen: never filtered (BR-012), created_at DESC then id ASC,
     * strictly after [after] (null = first page).
     */
    suspend fun loadAllKudosPage(after: KudosPageCursor?): LoadResult<List<KudosRecord>>

    /** One Kudos by id, re-read after a heart write; `Success(null)` when it no longer exists. */
    suspend fun loadKudos(id: String): LoadResult<KudosRecord?>

    /**
     * One Kudos by id with its images by position (F005 A23, FR-282). `Success(null)` when it does not exist (the images
     * are then not read); either read failing fails the whole load, 401 on either is Unauthorized.
     */
    suspend fun loadKudoDetail(id: String): LoadResult<KudoDetailData?>

    /** Total, receiver names and newest Kudos; any of the three reads failing fails the whole block. */
    suspend fun loadSpotlight(): LoadResult<SpotlightData>

    /** The caller's stats row (always exactly one) plus the 10 most recently opened gift boxes. */
    suspend fun loadStats(): LoadResult<KudosStatsData>

    /** Hashtags by name and receiver department codes, for the two filter dropdowns. */
    suspend fun loadFilterOptions(): LoadResult<FilterOptions>
}
