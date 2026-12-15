package com.thanhdnv.saa.ui.shell

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.thanhdnv.saa.SaaApplication
import com.thanhdnv.saa.auth.AuthRepository
import com.thanhdnv.saa.auth.AuthSessionState
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The body the signed-in shell shows (F001 SM-002, A6): one per bottom-bar tab, which the UI-only `BottomTab` maps onto
 * (ShellTabMapping).
 */
enum class SelectedTab { Home, Awards, Kudos, Profile }

/**
 * Shell-local UI state. The email and the session-expired dialog come from the root state (single source: the
 * session); this tracks the selected tab, the logout confirmation and an in-flight sign-out. [allKudosOpen] is the
 * All Kudos sub-screen of the Kudos tab (F005 A22, DEC-005) and [kudoDetailId] the Kudos detail sub-screen over it (A27,
 * DEC-007): the tab stays [SelectedTab.Kudos] while either is set. Opening a detail leaves [allKudosOpen] as it was, so
 * the opener (the tab or All Kudos) is what Back returns to. [writeKudoOpen] is the Write Kudo form (F007 A1), opened
 * from the Kudos tab or Home's FAB pen ([writeKudoFromHome]: Back and Huỷ then return to Home), and
 * [communityStandardsOpen] the Community Standards screen over it (FR-118).
 */
data class SignedInShellUiState(
    val selectedTab: SelectedTab = SelectedTab.Home,
    val allKudosOpen: Boolean = false,
    val kudoDetailId: String? = null,
    val writeKudoOpen: Boolean = false,
    val writeKudoFromHome: Boolean = false,
    val communityStandardsOpen: Boolean = false,
    val showLogoutConfirm: Boolean = false,
    val isLoggingOut: Boolean = false,
)

/**
 * The signed-in shell shared by Home, Awards, Kudos and Profile: selected tab and Back, logout with confirmation, the
 * session-expired OK, and the server check on every foreground. The repository calls never throw except for
 * cancellation, so no error UI exists here: offline validation is silent. A 401 during a data load, on Home, Awards or
 * Kudos, goes through the same [AuthRepository.validateSession] (called by that screen's loader); the root then shows
 * the expired dialog over the current tab only if the session became Rejected.
 */
class SignedInShellViewModel(private val authRepository: AuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(SignedInShellUiState())
    val uiState: StateFlow<SignedInShellUiState> = _uiState.asStateFlow()

    init {
        // The tab is never persisted: every session starts on Home (DEC-004). This ViewModel is Activity-scoped and
        // outlives a session, so reset on each entry into and exit from the shell; the exit reset means the next
        // entry is already on Home when the root swaps the shell in. SignedIn <-> Rejected stays inside the shell, so
        // the expired dialog shows over the tab the user is on.
        viewModelScope.launch {
            authRepository.sessionState
                .map { it is AuthSessionState.SignedIn || it is AuthSessionState.Rejected }
                .distinctUntilChanged()
                .drop(1) // the state this ViewModel was created in, which the default tab already matches
                .collect { _uiState.update { it.copy(selectedTab = SelectedTab.Home).withSubScreensClosed() } }
        }
    }

    /**
     * Tab switches never touch the session: the server check runs on foreground only ([onStarted]). Any selection
     * closes All Kudos, the Kudos detail, Write Kudo and Community Standards: re-tapping Kudos goes back to the tab
     * (FR-104, DEC-007), another tab leaves them.
     */
    fun onTabSelected(tab: SelectedTab) {
        _uiState.update { it.copy(selectedTab = tab).withSubScreensClosed() }
    }

    /** "View all Kudos" (a tap event, never an effect, so a rotation does not reopen it): All Kudos over the Kudos tab. */
    fun onOpenAllKudos() {
        _uiState.update { it.copy(selectedTab = SelectedTab.Kudos, allKudosOpen = true) }
    }

    /**
     * A Kudos card's tap (F005 A27): the detail of [kudosId] over the Kudos tab, a tap event like [onOpenAllKudos].
     * [SignedInShellUiState.allKudosOpen] is kept, so the opener shows again on Back.
     */
    fun onOpenKudoDetail(kudosId: String) {
        _uiState.update { it.copy(selectedTab = SelectedTab.Kudos, kudoDetailId = kudosId) }
    }

    /**
     * The send field of the Kudos tab (F007 A1, FR-116) or Home's FAB pen: the Write Kudo form over the Kudos tab, a tap
     * event. Opened from Home, closing it without a send goes back to Home ([SignedInShellUiState.writeKudoFromHome]).
     */
    fun onOpenWriteKudo() {
        _uiState.update {
            it.copy(selectedTab = SelectedTab.Kudos, writeKudoOpen = true, writeKudoFromHome = it.selectedTab == SelectedTab.Home)
        }
    }

    /** "Tiêu chuẩn cộng đồng" on the form (FR-118): Community Standards over it. Nothing opens without the form. */
    fun onOpenCommunityStandards() {
        _uiState.update { if (it.writeKudoOpen) it.copy(communityStandardsOpen = true) else it }
    }

    /** A Kudos was sent (FR-419): the form and Community Standards close, the Kudos tab shows. */
    fun onCloseWriteKudo() {
        _uiState.update { it.copy(writeKudoOpen = false, writeKudoFromHome = false, communityStandardsOpen = false) }
    }

    /**
     * System Back (and the sub-screens' top-bar back) closes the innermost sub-screen and stays on Kudos: Community
     * Standards first (the form shows again), then Write Kudo (to Home when it was opened from there), then the detail
     * (its opener shows), then All Kudos.
     * Otherwise, on Awards, Kudos or Profile (DEC-010): back to Home. On Home
     * the shell leaves Back unhandled, so the app exits.
     */
    fun onBack() {
        val state = _uiState.value
        when {
            state.communityStandardsOpen -> _uiState.update { it.copy(communityStandardsOpen = false) }
            state.writeKudoOpen && state.writeKudoFromHome -> onTabSelected(SelectedTab.Home)
            state.writeKudoOpen -> onCloseWriteKudo()
            state.kudoDetailId != null -> _uiState.update { it.copy(kudoDetailId = null) }
            state.allKudosOpen -> onTabSelected(SelectedTab.Kudos)
            else -> onTabSelected(SelectedTab.Home)
        }
    }

    fun onLogoutClick() {
        if (_uiState.value.isLoggingOut) return
        _uiState.update { it.copy(showLogoutConfirm = true) }
    }

    fun onLogoutCancel() {
        _uiState.update { it.copy(showLogoutConfirm = false) }
    }

    fun onLogoutConfirm() = endSession { authRepository.signOut() }

    fun onSessionExpiredOk() = endSession { authRepository.acknowledgeSessionRejection() }

    /**
     * Called once per lifecycle START of the shell (first show, and each return to the foreground), whichever tab is
     * open: catches a session revoked while the app was away.
     */
    fun onStarted() {
        viewModelScope.launch { authRepository.validateSession() }
    }

    /**
     * Runs a session-ending call once; repeats are ignored while it is in flight. It finishes even if this ViewModel
     * is cleared meanwhile (e.g. Back right after confirming), so a confirmed logout never stays half done. The tab
     * stays put while the call runs (no flash of Home behind a Profile logout); the session ending resets it. A failure
     * (e.g. storage) is logged, not rethrown: it must not crash from [viewModelScope], and the user can try again.
     */
    private fun endSession(action: suspend () -> Unit) {
        if (_uiState.value.isLoggingOut) return
        _uiState.update { it.copy(showLogoutConfirm = false, isLoggingOut = true) }
        viewModelScope.launch {
            try {
                withContext(NonCancellable) { action() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Ending the session failed: ${e.javaClass.simpleName}")
            } finally {
                _uiState.update { it.copy(showLogoutConfirm = false, isLoggingOut = false) }
            }
        }
    }

    private fun SignedInShellUiState.withSubScreensClosed() = copy(
        allKudosOpen = false,
        kudoDetailId = null,
        writeKudoOpen = false,
        writeKudoFromHome = false,
        communityStandardsOpen = false,
    )

    companion object {
        private const val TAG = "SignedInShellVM"

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SaaApplication
                SignedInShellViewModel(app.container.authRepository)
            }
        }
    }
}
