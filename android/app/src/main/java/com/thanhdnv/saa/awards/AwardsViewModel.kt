package com.thanhdnv.saa.awards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.thanhdnv.saa.SaaApplication
import com.thanhdnv.saa.auth.AuthRepository
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.home.BlockLoader
import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.home.dataOrNull
import com.thanhdnv.saa.home.isRunning
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The Awards screen's own award list and the selected award. */
data class AwardsState(val awards: BlockState<List<AwardRecord>>, val selection: AwardsSelection) {
    /**
     * The Close / Retry popup, for this screen's load only (Home's blocks never reach it). A confirmed 401 is
     * [BlockState.SessionRejected], not [BlockState.Failed], so the popup never stacks on the F001 expired dialog.
     */
    val showErrorPopup: Boolean
        get() = awards is BlockState.Failed
}

/**
 * Award data and selection of the Awards tab (F004 A6-A10, SM-001; F001 BR-005). Activity-scoped like `HomeViewModel`
 * but independent of it: it loads its own list on the first [onOpened] of a session, and afterwards only
 * pull-to-refresh and the popup's Retry load. Tab switches, rotation and language changes keep data and selection.
 * `SignedOut` cancels the request and resets both; `Rejected` keeps both while the F001 dialog shows. A 401 asks
 * [AuthRepository.validateSession]; only a confirmed rejection hands over to that dialog, otherwise it is a failure.
 */
class AwardsViewModel(
    private val authRepository: AuthRepository,
    awardRepository: AwardRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(INITIAL_STATE)
    val state: StateFlow<AwardsState> = _state.asStateFlow()

    private val loader = BlockLoader(
        scope = viewModelScope,
        state = _state,
        select = { it.awards },
        write = ::withAwards,
        sessionReady = authRepository::awaitSessionReady,
        fetch = awardRepository::loadAwards,
        isSessionRejected = ::isSessionRejected,
    )

    init {
        viewModelScope.launch {
            authRepository.sessionState.collect { if (it is AuthSessionState.SignedOut) reset() }
        }
    }

    /** The Awards route was composed: loads once per session, then no-op (tab return, rotation, entry points). */
    fun onOpened() {
        if (loader.current == BlockState.Idle && authRepository.sessionState.value is AuthSessionState.SignedIn) {
            loader.load()
        }
    }

    /**
     * ABOUT AWARD (null) or a Home card's "Chi tiết" (its id). Against data already on screen an id it does not hold
     * falls back to the first award at once, so a later refresh never jumps to it; before any data the id waits for it.
     */
    fun openAt(awardId: String?) = _state.update { state ->
        val opened = state.selection.openAt(awardId)
        val shownIds = state.awards.dataOrNull()?.map(AwardRecord::id)
        state.copy(selection = shownIds?.let(opened::reconciled) ?: opened)
    }

    fun onAwardSelected(awardId: String) = updateSelection { it.select(awardId) }

    fun onScrollHandled() = updateSelection { it.scrollHandled() }

    /** Reloads behind the data on screen. Ignored before the first open, while a request runs, or after a 401. */
    fun onPullToRefresh() {
        val awards = loader.current
        if (awards == BlockState.Idle || awards.isRunning || awards is BlockState.SessionRejected) return
        loader.load()
    }

    /** Retry on the popup: reloads only a failed load. */
    fun onErrorRetry() = loader.loadIfFailed()

    /** Close on the popup: old data stays; without data the area turns blank with the reload hint. */
    fun onErrorClose() = loader.close()

    private fun updateSelection(change: (AwardsSelection) -> AwardsSelection) =
        _state.update { it.copy(selection = change(it.selection)) }

    private fun reset() {
        loader.cancel()
        _state.value = INITIAL_STATE
    }

    /** Same rule as `HomeViewModel`: a session another screen already saw rejected needs no second server check. */
    private suspend fun isSessionRejected(): Boolean {
        if (authRepository.sessionState.value is AuthSessionState.Rejected) return true
        authRepository.validateSession()
        return authRepository.sessionState.value is AuthSessionState.Rejected
    }

    companion object {
        private val INITIAL_STATE = AwardsState(BlockState.Idle, AwardsSelection())

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SaaApplication).container
                AwardsViewModel(container.authRepository, container.awardRepository)
            }
        }
    }
}

/** Puts a new award block in [state]. Whenever data lands (load, refresh, Close), the selection is checked against it. */
private fun withAwards(state: AwardsState, awards: BlockState<List<AwardRecord>>): AwardsState {
    val selection = if (awards is BlockState.Loaded) {
        state.selection.reconciled(awards.data.map(AwardRecord::id))
    } else {
        state.selection
    }
    return AwardsState(awards, selection)
}
