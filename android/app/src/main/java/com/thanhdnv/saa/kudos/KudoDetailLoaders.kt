package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.auth.AuthRepository
import com.thanhdnv.saa.auth.isSessionRejected
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.home.BlockLoader
import com.thanhdnv.saa.home.BlockState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * The Kudo detail (F005 A24, SM-004): one more [BlockLoader] outside the tab's five and the All Kudos list, so their
 * popups, refresh and filters never see it. The read goes by id on every [open] (BR-014: the old card is dropped, a
 * spinner shows); [refresh], [retryFailed] and [closeFailed] work on the Kudos opened last. The row also reaches
 * [hearts] with the stamp read when the request left, so the detail's heart is the entry the lists read (FR-286).
 */
internal class KudoDetailLoaders(
    scope: CoroutineScope,
    private val state: MutableStateFlow<KudosState>,
    auth: AuthRepository,
    private val kudos: KudosRepository,
    private val hearts: KudosHeartStore,
) {
    private var kudosId: String? = null

    private val block = BlockLoader(
        scope, state,
        select = { it.kudoDetail },
        write = { s, detail -> s.copy(kudoDetail = detail) },
        sessionReady = auth::awaitSessionReady,
        fetch = ::fetch,
        isSessionRejected = auth::isSessionRejected,
    )

    /** Every open reads the Kudos again: the request in flight and the old card are dropped, a spinner shows. */
    fun open(id: String) {
        kudosId = id
        dropData()
        block.load()
    }

    /** Pull in any state: a card on screen reloads behind itself; any other state (hint, not found, spinner) loads plain. */
    fun refresh() {
        if (kudosId == null) return
        if (!state.value.kudoDetail.showsCard) dropData()
        block.load()
    }

    /** Retry on the popup: reloads when the read failed, behind the card if one was kept. */
    fun retryFailed() = block.loadIfFailed()

    /** Close on the popup: the card stays, or the blank screen shows the reload hint. */
    fun closeFailed() = block.close()

    fun cancel() {
        block.cancel()
        kudosId = null
    }

    /** `Loading` and not `started()`: that would keep the old data behind a refresh indicator. */
    private fun dropData() = state.update { it.copy(kudoDetail = BlockState.Loading) }

    /** The stamp is read when the request leaves; a null row (no such Kudos) is [KudoDetailLookup.NotFound], not a failure. */
    private suspend fun fetch(): LoadResult<KudoDetailLookup> {
        val id = checkNotNull(kudosId) { "the detail is loaded only after open" }
        val sentAt = hearts.listRequestStamp()
        return when (val result = kudos.loadKudoDetail(id)) {
            is LoadResult.Success -> {
                currentCoroutineContext().ensureActive() // cancelled by a reopen or reset: this answer is stale
                val detail = result.value
                if (detail == null) {
                    LoadResult.Success(KudoDetailLookup.NotFound)
                } else {
                    hearts.onServerRecords(listOf(detail.record), sentAt)
                    LoadResult.Success(KudoDetailLookup.Found(detail))
                }
            }
            LoadResult.Failure -> LoadResult.Failure
            LoadResult.Unauthorized -> LoadResult.Unauthorized
        }
    }
}

/** A card (not "not found", no spinner) is on screen: the state a pull reloads behind. */
private val BlockState<KudoDetailLookup>.showsCard: Boolean
    get() = this is BlockState.Loaded && data is KudoDetailLookup.Found
