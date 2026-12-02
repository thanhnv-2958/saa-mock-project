package com.thanhdnv.saa.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.thanhdnv.saa.SaaApplication
import com.thanhdnv.saa.auth.AuthRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Home-local UI state. The email and the session-expired dialog come from the root state (single source: the
 * session); this only tracks the logout confirmation and an in-flight sign-out.
 */
data class HomeUiState(val showLogoutConfirm: Boolean = false, val isLoggingOut: Boolean = false)

/**
 * Logout with confirmation, the session-expired OK, and the server check on every foreground. The repository calls
 * never throw except for cancellation (phase 05 contract), so no error UI exists here: offline validation is silent.
 */
class HomeViewModel(private val authRepository: AuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun onLogoutClick() {
        if (_uiState.value.isLoggingOut) return
        _uiState.update { it.copy(showLogoutConfirm = true) }
    }

    fun onLogoutCancel() {
        _uiState.update { it.copy(showLogoutConfirm = false) }
    }

    fun onLogoutConfirm() = endSession { authRepository.signOut() }

    fun onSessionExpiredOk() = endSession { authRepository.acknowledgeSessionRejection() }

    /** Called on every lifecycle START of Home: catches a session revoked while the app was away. */
    fun onStarted() {
        viewModelScope.launch { authRepository.validateSession() }
    }

    /**
     * Runs a session-ending call once; repeats are ignored while it is in flight. It finishes even if this ViewModel
     * is cleared meanwhile (e.g. Back right after confirming), so a confirmed logout never stays half done. Afterwards
     * the state resets: the root has moved to Login, and this ViewModel (Activity-scoped) serves the next session.
     */
    private fun endSession(action: suspend () -> Unit) {
        if (_uiState.value.isLoggingOut) return
        _uiState.value = HomeUiState(isLoggingOut = true)
        viewModelScope.launch {
            try {
                withContext(NonCancellable) { action() }
            } finally {
                _uiState.value = HomeUiState()
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SaaApplication
                HomeViewModel(app.container.authRepository)
            }
        }
    }
}
