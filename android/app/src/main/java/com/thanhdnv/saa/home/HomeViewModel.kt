package com.thanhdnv.saa.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.thanhdnv.saa.SaaApplication
import com.thanhdnv.saa.auth.AuthRepository
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.awards.AwardRecord
import com.thanhdnv.saa.awards.AwardRepository
import com.thanhdnv.saa.event.EventRecord
import com.thanhdnv.saa.event.EventRepository
import java.time.Clock
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Both Home data blocks. [showErrorPopup] is the one combined Close / Retry popup. */
data class HomeState(val event: BlockState<EventRecord>, val awards: BlockState<List<AwardRecord>>) {
    /**
     * One popup for the whole screen: it opens once a block has failed and no block is still loading or refreshing,
     * so a fast failure waits for the slower block and the popup then covers both. A confirmed 401 suppresses it:
     * then only the F001 expired dialog shows.
     */
    val showErrorPopup: Boolean
        get() = (event is BlockState.Failed || awards is BlockState.Failed) &&
            !event.isRunning && !awards.isRunning &&
            event !is BlockState.SessionRejected && awards !is BlockState.SessionRejected
}

/**
 * Event and award data of the signed-in shell (F003 SM-001, F004 SM-001). Activity-scoped, so it outlives a session:
 * it loads both blocks on entering `SignedIn` from the start or from `SignedOut`, and resets to Idle on `SignedOut`.
 * Rotation, tab switches and foreground never reload. After that only pull-to-refresh (both blocks) and the popup's
 * Retry (failed blocks only) load. A 401 asks [AuthRepository.validateSession]; only a confirmed rejection hands
 * over to the F001 session-expired dialog, otherwise it is an ordinary failure.
 */
class HomeViewModel(
    private val authRepository: AuthRepository,
    eventRepository: EventRepository,
    awardRepository: AwardRepository,
    clock: Clock = Clock.systemUTC(),
) : ViewModel() {
    private val _state = MutableStateFlow(IDLE_STATE)
    val state: StateFlow<HomeState> = _state.asStateFlow()

    /** The current instant, updated at every minute boundary while collected (stops with the UI, fresh on return). */
    val now: StateFlow<Instant> =
        minuteTicks(clock).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), clock.instant())

    private val eventLoader = BlockLoader(
        scope = viewModelScope,
        state = _state,
        select = { it.event },
        write = { state, event -> state.copy(event = event) },
        sessionReady = authRepository::awaitSessionReady,
        fetch = eventRepository::loadEvent,
        isSessionRejected = ::isSessionRejected,
    )
    private val awardsLoader = BlockLoader(
        scope = viewModelScope,
        state = _state,
        select = { it.awards },
        write = { state, awards -> state.copy(awards = awards) },
        sessionReady = authRepository::awaitSessionReady,
        fetch = awardRepository::loadAwards,
        isSessionRejected = ::isSessionRejected,
    )
    private val loaders = listOf(eventLoader, awardsLoader)
    private var previousSession: AuthSessionState? = null

    init {
        viewModelScope.launch { authRepository.sessionState.collect(::onSession) }
    }

    /** Reloads both blocks, content staying visible. Ignored while any block loads, before sign-in, or after a 401. */
    fun onPullToRefresh() {
        if (sessionRejected() || loaders.any { it.current == BlockState.Idle || it.current.isRunning }) return
        loaders.forEach { it.load() }
    }

    /** Retry on the popup: reloads only the blocks that failed. */
    fun onErrorRetry() {
        if (sessionRejected()) return
        loaders.forEach { it.loadIfFailed() }
    }

    /** Close on the popup: old data stays as it is; a block without data becomes blank with the reload hint. */
    fun onErrorClose() {
        if (sessionRejected()) return
        loaders.forEach { it.close() }
    }

    private fun sessionRejected() = loaders.any { it.current is BlockState.SessionRejected }

    private fun onSession(session: AuthSessionState) {
        val previous = previousSession
        previousSession = session
        when (session) {
            is AuthSessionState.SignedIn ->
                if (previous == null || previous is AuthSessionState.Loading || previous is AuthSessionState.SignedOut) {
                    loaders.forEach { it.load() }
                }
            is AuthSessionState.SignedOut -> {
                loaders.forEach { it.cancel() }
                _state.value = IDLE_STATE
            }
            is AuthSessionState.Loading, is AuthSessionState.Rejected -> Unit
        }
    }

    /** A 401: the second block to see it reuses the first one's answer instead of asking the server again. */
    private suspend fun isSessionRejected(): Boolean {
        if (authRepository.sessionState.value is AuthSessionState.Rejected) return true
        authRepository.validateSession()
        return authRepository.sessionState.value is AuthSessionState.Rejected
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private val IDLE_STATE = HomeState(BlockState.Idle, BlockState.Idle)

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SaaApplication).container
                HomeViewModel(container.authRepository, container.eventRepository, container.awardRepository)
            }
        }
    }
}
