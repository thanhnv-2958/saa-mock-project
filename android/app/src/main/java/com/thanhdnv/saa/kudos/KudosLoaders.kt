package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.auth.AuthRepository
import com.thanhdnv.saa.auth.isSessionRejected
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.home.BlockLoader
import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.home.dataOrNull
import com.thanhdnv.saa.home.isRunning
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * The five independent blocks of the Kudos tab (F005 A1): Highlight, All Kudos, Spotlight, stats + gifts and filter
 * options, each a [BlockLoader] over one [state]. Every request waits for the session first; a 401 asks the session
 * check. The two lists read the filter and take a [hearts] stamp when their request leaves, and pass their fresh rows
 * with that stamp to [hearts], so a refresh starting or a Close re-showing old rows never touches the hearts, and a
 * late answer never undoes a heart that settled after its request left.
 */
internal class KudosLoaders(
    private val scope: CoroutineScope,
    private val state: MutableStateFlow<KudosState>,
    private val auth: AuthRepository,
    kudos: KudosRepository,
    private val hearts: KudosHeartStore,
) {
    private fun <T : Any> loader(
        select: (KudosState) -> BlockState<T>,
        write: (KudosState, BlockState<T>) -> KudosState,
        fetch: suspend () -> LoadResult<T>,
    ) = BlockLoader(scope, state, select, write, auth::awaitSessionReady, fetch, auth::isSessionRejected)

    private val highlight = loader({ it.highlight }, ::withHighlight) { listRequest(kudos::loadHighlight) }
    private val allKudos =
        loader({ it.allKudos }, { s, block -> s.copy(allKudos = block) }) { listRequest(kudos::loadAllKudos) }
    private val spotlight = loader({ it.spotlight }, { s, block -> s.copy(spotlight = block) }, kudos::loadSpotlight)
    private val stats = loader({ it.stats }, { s, block -> s.copy(stats = block) }, kudos::loadStats)
    private val filterOptions =
        loader({ it.filterOptions }, { s, block -> s.copy(filterOptions = block) }, kudos::loadFilterOptions)

    private val all = listOf(highlight, allKudos, spotlight, stats, filterOptions)

    /** Before the first open of the session (or after a reset) every block is Idle. */
    val neverOpened: Boolean get() = all.all { it.current == BlockState.Idle }

    fun loadAll() = all.forEach { it.load() }

    /** Pull: every block already opened and not loading reloads behind its data (F005 A2). */
    fun refreshOpenedBlocks() =
        all.filter { it.current != BlockState.Idle && !it.current.isRunning }.forEach { it.load() }

    fun retryFailed() = all.forEach { it.loadIfFailed() }

    fun closeFailed() = all.forEach { it.close() }

    /**
     * The filter changed: both lists drop the old filter's cards and show a spinner (SM-001 Loaded -> Loading), and a
     * request of the old filter still in flight is cancelled so its late answer never lands. Before the first open
     * nothing loads: that open reads the filter.
     */
    fun reloadLists() {
        if (neverOpened) return
        highlight.cancel()
        allKudos.cancel()
        state.update { it.copy(highlight = BlockState.Loading, allKudos = BlockState.Loading) }
        highlight.load()
        allKudos.load()
    }

    fun cancelAll() = all.forEach { it.cancel() }

    /** A list request leaving now, with the filter and the heart stamp of this moment; its rows go to [hearts]. */
    private suspend fun listRequest(
        load: suspend (KudosFilter) -> LoadResult<List<KudosRecord>>,
    ): LoadResult<List<KudosRecord>> {
        val sentAt = hearts.listRequestStamp()
        return load(state.value.filter).alsoOnSuccess { hearts.onServerRecords(it, sentAt) }
    }
}

/** New Highlight block; whenever cards are on screen the carousel page is pulled within them (fewer after a reload). */
private fun withHighlight(state: KudosState, block: BlockState<List<KudosRecord>>): KudosState {
    val page = block.dataOrNull()?.let { HighlightPaging.clamp(state.highlightPage, it.size) } ?: state.highlightPage
    return state.copy(highlight = block, highlightPage = page)
}

private inline fun <T> LoadResult<T>.alsoOnSuccess(action: (T) -> Unit): LoadResult<T> =
    also { if (it is LoadResult.Success) action(it.value) }
