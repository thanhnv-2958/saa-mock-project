package com.thanhdnv.saa.kudos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.thanhdnv.saa.SaaApplication
import com.thanhdnv.saa.auth.AuthRepository
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.home.dataOrNull
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * State of the Kudos tab (F005 SM-001, F006 SM-001, F001 BR-006). Activity-scoped like `AwardsViewModel`: the first
 * [onOpened] of a session loads five independent blocks; afterwards only pull-to-refresh, the popup's Retry and filter
 * changes load. Blocks, filters, the carousel page and hearts survive tab switches, rotation and language changes;
 * `Rejected` keeps them while the F001 dialog shows, `SignedOut` cancels everything and starts from `KudosState()`.
 * A 401 on a read asks the session check; a heart write never does (its errors are one [KudosEvent.HeartFailed]).
 * The All Kudos screen (F005 A19, A20) lives in the same state: its paged list is a sixth block outside the five,
 * reloaded from page 1 on every [onAllKudosOpened]; a later page that fails is one [KudosEvent.AllKudosPageFailed].
 * The Kudo detail (F005 A24, SM-004) is a seventh block with its own popup, read by id on every [onKudoDetailOpened].
 */
class KudosViewModel(
    private val authRepository: AuthRepository,
    kudosRepository: KudosRepository,
    heartRepository: KudosHeartRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(KudosState())
    val state: StateFlow<KudosState> = _state.asStateFlow()

    // One-shot: each event reaches one collector once. Buffered while no route collects (another tab is showing).
    private val eventChannel = Channel<KudosEvent>(Channel.BUFFERED)
    val events: Flow<KudosEvent> = eventChannel.receiveAsFlow()

    private val heartStore = KudosHeartStore(
        scope = viewModelScope,
        state = _state,
        sessionReady = authRepository::awaitSessionReady,
        kudosRepository = kudosRepository,
        heartRepository = heartRepository,
        onFailed = { eventChannel.trySend(KudosEvent.HeartFailed) },
    )
    private val loaders = KudosLoaders(viewModelScope, _state, authRepository, kudosRepository, heartStore)
    private val allKudosLoaders = AllKudosLoaders(
        scope = viewModelScope,
        state = _state,
        auth = authRepository,
        kudos = kudosRepository,
        hearts = heartStore,
        onPageFailed = { eventChannel.trySend(KudosEvent.AllKudosPageFailed) },
    )

    private val kudoDetailLoaders = KudoDetailLoaders(viewModelScope, _state, authRepository, kudosRepository, heartStore)

    init {
        viewModelScope.launch {
            authRepository.sessionState.collect {
                when (it) {
                    is AuthSessionState.SignedOut -> reset()
                    // The F001 dialog takes over: a page still in flight must not queue a toast under it.
                    is AuthSessionState.Rejected -> allKudosLoaders.leave()
                    else -> Unit
                }
            }
        }
    }

    /** The Kudos route was composed: loads once per session, then no-op (tab return, entry points, rotation). */
    fun onOpened() {
        if (loaders.neverOpened && authRepository.sessionState.value is AuthSessionState.SignedIn) loaders.loadAll()
    }

    /** Reloads every opened block that is not loading, behind its data; filters stay. Ignored after a confirmed 401. */
    fun onPullToRefresh() = unlessSessionRejected { loaders.refreshOpenedBlocks() }

    /** Retry on the popup: reloads only the failed blocks. */
    fun onErrorRetry() = unlessSessionRejected { loaders.retryFailed() }

    /** Close on the popup: old data stays; a block without data turns blank with the reload hint. */
    fun onErrorClose() = unlessSessionRejected { loaders.closeFailed() }

    /** "View all Kudos" was tapped (a tap, never a composable effect): page 1 loads again, old cards go (BR-013). */
    fun onAllKudosOpened() {
        if (authRepository.sessionState.value is AuthSessionState.SignedIn) unlessSessionRejected { allKudosLoaders.open() }
    }

    /** Pull on All Kudos: page 1 again behind the cards; a page in flight is dropped. */
    fun onAllKudosPullToRefresh() = unlessSessionRejected { allKudosLoaders.refresh() }

    /** Retry on the All Kudos popup: reloads page 1 when it failed. */
    fun onAllKudosErrorRetry() = unlessSessionRejected { allKudosLoaders.retryFailed() }

    /** Close on the All Kudos popup: cards stay, or the blank list shows the reload hint. */
    fun onAllKudosErrorClose() = unlessSessionRejected { allKudosLoaders.closeFailed() }

    /** The list scrolled near its end: the next page, only when SM-003 allows it; a failure is one toast event. */
    fun onAllKudosLoadMore() = unlessSessionRejected { allKudosLoaders.loadMore() }

    /**
     * All Kudos closed (its back, system Back, a tab, a re-tap): a page in flight is dropped, so its failure never
     * becomes a toast after the user left, nor an event waiting for the next open. The cards stay until that open.
     */
    fun onAllKudosClosed() = allKudosLoaders.leave()

    /**
     * A card body or "Xem chi tiết" was tapped (a tap, never an effect): the old card goes and [kudosId] is read (BR-014).
     * Returns false when nothing was opened (signed out, or a rejected session waiting for the F001 dialog): the shell
     * then stays where it is instead of showing a detail that holds another Kudos or never loads.
     */
    fun onKudoDetailOpened(kudosId: String): Boolean {
        if (authRepository.sessionState.value !is AuthSessionState.SignedIn || _state.value.isSessionRejected) return false
        kudoDetailLoaders.open(kudosId)
        return true
    }

    /** Pull on the detail, in any state: a card reloads behind itself, any other state shows the spinner. */
    fun onKudoDetailPullToRefresh() = unlessSessionRejected { kudoDetailLoaders.refresh() }

    /** Retry on the detail popup: reloads the Kudos when the read failed. */
    fun onKudoDetailErrorRetry() = unlessSessionRejected { kudoDetailLoaders.retryFailed() }

    /** Close on the detail popup: the card stays, or the blank screen shows the reload hint. */
    fun onKudoDetailErrorClose() = unlessSessionRejected { kudoDetailLoaders.closeFailed() }

    /** A Hashtag dropdown row; the selected one clears the hashtag. */
    fun onHashtagSelected(id: String) = changeFilter { it.selectHashtag(id) }

    /** A Phòng ban dropdown row; the selected one clears the department. */
    fun onDepartmentSelected(code: String) = changeFilter { it.selectDepartment(code) }

    /** A hashtag chip on a card; the selected one keeps the filter (no reload). */
    fun onCardHashtagTap(id: String) = changeFilter { it.tapCardHashtag(id) }

    /** The carousel settled on [page]; stored within the cards on screen so a tab return shows the same card. */
    fun onHighlightPageChanged(page: Int) = _state.update {
        it.copy(highlightPage = HighlightPaging.clamp(page, it.highlight.dataOrNull()?.size ?: 0))
    }

    /** The heart button of a card in any list, All Kudos included (F006 A1). */
    fun onHeartTap(kudosId: String) = heartStore.onHeartTap(kudosId)

    /** New filter: back to page 1, and only Highlight and All Kudos reload (BR-003). Same filter: nothing happens. */
    private fun changeFilter(change: (KudosFilter) -> KudosFilter) = unlessSessionRejected {
        val current = _state.value.filter
        val next = change(current)
        if (next != current) {
            _state.update { it.copy(filter = next, highlightPage = 0) }
            loaders.reloadLists()
        }
    }

    /** The F001 dialog owns the screen after a confirmed 401: user actions on the blocks wait for its OK. */
    private inline fun unlessSessionRejected(action: () -> Unit) {
        if (!_state.value.isSessionRejected) action()
    }

    private fun reset() {
        loaders.cancelAll()
        allKudosLoaders.cancel()
        kudoDetailLoaders.cancel()
        heartStore.cancel()
        _state.value = KudosState()
        // A heart or page error the previous session never showed must not pop up in the next one.
        while (eventChannel.tryReceive().isSuccess) {
            // dropped unseen
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SaaApplication).container
                KudosViewModel(container.authRepository, container.kudosRepository, container.kudosHeartRepository)
            }
        }
    }
}
