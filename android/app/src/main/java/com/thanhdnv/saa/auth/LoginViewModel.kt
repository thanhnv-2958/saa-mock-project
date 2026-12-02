package com.thanhdnv.saa.auth

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.thanhdnv.saa.SaaApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Drives "LOGIN With Google" (SM-001): idle -> loading -> success | error(type) | cancelled (back to idle).
 * Holds error types only, so a language switch re-renders the message in the new language.
 * Activity-scoped: when the session ends (logout, expired-session OK) Login comes back with this same instance,
 * so the state returns to idle then; otherwise Success would block every later tap.
 */
class LoginViewModel(
    private val idTokenProvider: GoogleIdTokenProvider,
    private val authRepository: AuthRepository,
    private val connectivityChecker: ConnectivityChecker,
) : ViewModel() {
    private val _uiState = MutableStateFlow<SignInUiState>(SignInUiState.Idle)
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()

    init {
        // Read now, not when the collector starts: a change made in between must still count as a change.
        var wasSignedOut = authRepository.sessionState.value is AuthSessionState.SignedOut
        viewModelScope.launch {
            authRepository.sessionState.collect { session ->
                val signedOut = session is AuthSessionState.SignedOut
                if (signedOut && !wasSignedOut) onSessionEnded()
                wasSignedOut = signedOut
            }
        }
    }

    /** @param activityContext the current Activity; held only while the picker is open, never stored. */
    fun onLoginClick(activityContext: Context) {
        val current = _uiState.value
        if (current == SignInUiState.Loading || current == SignInUiState.Success) return // BR-003
        // Credential Manager has no "offline" error, so check before opening the picker (DEC-001).
        if (!connectivityChecker.isOnline()) {
            _uiState.value = SignInUiState.Error(SignInErrorType.Network)
            return
        }
        _uiState.value = SignInUiState.Loading
        viewModelScope.launch { _uiState.value = signIn(activityContext) }
    }

    /** Fresh start for the next sign-in: no Success, no stale error. A running sign-in keeps its guard (BR-003). */
    private fun onSessionEnded() {
        _uiState.update { if (it == SignInUiState.Loading) it else SignInUiState.Idle }
    }

    private suspend fun signIn(activityContext: Context): SignInUiState {
        val nonce = GoogleSignInNonce.create()
        val idToken = try {
            idTokenProvider.getIdToken(activityContext, nonce.hashed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return when (val failure = SignInFailureClassifier.classify(e)) {
                SignInFailure.Cancelled -> SignInUiState.Idle // BR-002: no error line
                is SignInFailure.Failed -> {
                    Log.w(TAG, "Account picker failed: ${e.javaClass.simpleName}")
                    SignInUiState.Error(failure.type)
                }
            }
        }
        return when (val result = authRepository.signInWithGoogle(idToken, nonce.raw)) {
            SignInResult.Success -> SignInUiState.Success
            is SignInResult.Failure -> SignInUiState.Error(result.type)
        }
    }

    companion object {
        private const val TAG = "LoginViewModel"

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SaaApplication).container
                LoginViewModel(container.googleIdTokenProvider, container.authRepository, container.connectivityChecker)
            }
        }
    }
}
