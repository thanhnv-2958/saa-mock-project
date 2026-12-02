package com.thanhdnv.saa.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.thanhdnv.saa.SaaApplication
import com.thanhdnv.saa.auth.AuthRepository
import com.thanhdnv.saa.auth.AuthSessionState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** The single root the app shows. Login and the signed-in shell are never stacked: Back from either leaves the app. */
sealed interface RootUiState {
    /** The stored session has not been read yet; the splash stays up meanwhile (phase 07). */
    data object Loading : RootUiState

    data object Login : RootUiState

    /** @param showSessionExpired the server rejected the session: the shell stays underneath until the user taps OK. */
    data class SignedIn(val email: String, val showSessionExpired: Boolean) : RootUiState
}

/** Route guard: maps the auth session to the root screen. Holds no state of its own. */
class AppRootViewModel(authRepository: AuthRepository) : ViewModel() {
    val uiState: StateFlow<RootUiState> = authRepository.sessionState
        .map(::toRootUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, toRootUiState(authRepository.sessionState.value))

    /** False until the stored session has been read; polled by the splash screen's keep-on-screen condition. */
    val isReady: Boolean get() = uiState.value !is RootUiState.Loading

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SaaApplication
                AppRootViewModel(app.container.authRepository)
            }
        }
    }
}

private fun toRootUiState(session: AuthSessionState): RootUiState = when (session) {
    AuthSessionState.Loading -> RootUiState.Loading
    AuthSessionState.SignedOut -> RootUiState.Login
    is AuthSessionState.SignedIn -> RootUiState.SignedIn(session.email, showSessionExpired = false)
    is AuthSessionState.Rejected -> RootUiState.SignedIn(session.email, showSessionExpired = true)
}
