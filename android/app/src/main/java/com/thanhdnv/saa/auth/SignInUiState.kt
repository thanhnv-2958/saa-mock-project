package com.thanhdnv.saa.auth

/** Login screen sign-in state machine (SM-001). Errors carry a type; the UI picks the localized text. */
sealed interface SignInUiState {
    data object Idle : SignInUiState

    /** A sign-in is running: the button shows the spinner and further taps are ignored (BR-003). */
    data object Loading : SignInUiState

    data class Error(val type: SignInErrorType) : SignInUiState

    /** A session exists; the caller navigates to Home. */
    data object Success : SignInUiState
}
