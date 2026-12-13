package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.auth.AuthRepository
import com.thanhdnv.saa.auth.isSessionRejected
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.home.BlockLoader
import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.home.dataOrNull
import com.thanhdnv.saa.home.sessionRejected
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The All Kudos list (F005 A19, A20): the first page is a sixth [BlockLoader] outside the tab's five, so the tab's
 * popup, refresh and filters never see it; the following pages are one [loadMore] job guarded by SM-003. Both jobs
 * read the heart stamp when their request leaves and hand their rows to [hearts], like the tab's lists. Every
 * transition that starts over ([open], [refresh], [cancel]) cancels a page in flight, and a result is only applied
 * while its job is still active, so a late page never lands after a reopen or pull.
 */
internal class AllKudosLoaders(
    private val scope: CoroutineScope,
    private val state: MutableStateFlow<KudosState>,
    private val auth: AuthRepository,
    private val kudos: KudosRepository,
    private val hearts: KudosHeartStore,
    private val onPageFailed: () -> Unit,
) {
    private val firstPage = BlockLoader(
        scope, state,
        select = { it.allKudosList },
        write = { s, block -> s.copy(allKudosList = block) },
        sessionReady = auth::awaitSessionReady,
        fetch = ::fetchFirstPage,
        isSessionRejected = auth::isSessionRejected,
    )
    private var moreJob: Job? = null

    /** Every open reads page 1 again (BR-013): old cards go, a spinner shows. */
    fun open() {
        cancel()
        state.update { it.copy(allKudosList = BlockState.Loading, allKudosTail = AllKudosTail.Idle) }
        firstPage.load()
    }

    /** Pull: page 1 again behind the cards; a page in flight is dropped and the tail starts over. */
    fun refresh() {
        cancelMore()
        state.update { it.copy(allKudosTail = AllKudosTail.Idle) }
        firstPage.load()
    }

    fun retryFailed() = firstPage.loadIfFailed()

    fun closeFailed() = firstPage.close()

    fun cancel() {
        firstPage.cancel()
        cancelMore()
    }

    /**
     * The screen closed (or a detail opened over it): a page in flight is dropped, and the tail it had marked loading goes
     * back to idle. An end of list stays, so coming back from a detail asks for no further page; the next [open] reloads anyway.
     */
    fun leave() {
        cancelMore()
        state.update { if (it.allKudosTail == AllKudosTail.LoadingMore) it.copy(allKudosTail = AllKudosTail.Idle) else it }
    }

    /** The next page, only while the list is loaded, not refreshing, and the tail idle (SM-003). */
    fun loadMore() {
        var started = false
        state.update { current ->
            started = current.canLoadMoreAllKudos()
            if (started) current.copy(allKudosTail = AllKudosTail.LoadingMore) else current
        }
        if (!started) return
        moreJob = scope.launch { fetchNextPage() }
    }

    private suspend fun fetchNextPage() {
        // The cursor is read when the request leaves: the last card of the list as it is now.
        val cursor = AllKudosPaging.cursor(state.value.allKudosList.dataOrNull().orEmpty())
        val sentAt = hearts.listRequestStamp()
        val result = if (auth.awaitSessionReady()) kudos.loadAllKudosPage(cursor) else LoadResult.Failure
        val rejected = result is LoadResult.Unauthorized && auth.isSessionRejected()
        currentCoroutineContext().ensureActive() // cancelled by a reopen, pull or reset: this answer is stale
        when {
            result is LoadResult.Success -> {
                hearts.onServerRecords(result.value, sentAt)
                state.update { it.withNextPage(result.value) }
            }
            rejected -> state.update {
                it.copy(allKudosList = it.allKudosList.sessionRejected(), allKudosTail = AllKudosTail.Idle)
            }
            else -> {
                state.update { it.copy(allKudosTail = AllKudosTail.Idle) }
                onPageFailed()
            }
        }
    }

    /** Page 1 of the list: the heart stamp and the tail follow the rows, in the same request the block shows. */
    private suspend fun fetchFirstPage(): LoadResult<List<KudosRecord>> {
        val sentAt = hearts.listRequestStamp()
        val result = kudos.loadAllKudosPage(null)
        if (result is LoadResult.Success) {
            currentCoroutineContext().ensureActive()
            hearts.onServerRecords(result.value, sentAt)
            state.update { it.copy(allKudosTail = AllKudosPaging.tailAfter(result.value)) }
        }
        return result
    }

    private fun cancelMore() {
        moreJob?.cancel()
        moreJob = null
    }
}

private fun KudosState.canLoadMoreAllKudos(): Boolean {
    val list = allKudosList as? BlockState.Loaded ?: return false
    return !list.refreshing && list.data.isNotEmpty() && allKudosTail == AllKudosTail.Idle
}

/**
 * The page lands after the last card (ALG-004), minus any id already shown (the list is keyed by id), and the tail
 * follows the page as the server sent it; nothing changes when the list is not loaded.
 */
private fun KudosState.withNextPage(page: List<KudosRecord>): KudosState {
    val list = allKudosList as? BlockState.Loaded ?: return this
    val known = list.data.mapTo(HashSet()) { it.id }
    val fresh = page.filter { known.add(it.id) }
    return copy(allKudosList = BlockState.Loaded(list.data + fresh), allKudosTail = AllKudosPaging.tailAfter(page))
}
