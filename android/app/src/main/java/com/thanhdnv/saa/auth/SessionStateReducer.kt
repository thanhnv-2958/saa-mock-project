package com.thanhdnv.saa.auth

import io.github.jan.supabase.auth.status.SessionStatus

/** Pure mapping from the SDK's session status plus what the app knows about storage to [AuthSessionState]. */
internal object SessionStateReducer {
    /**
     * @param rejected the server refused the session (SDK delete was blocked, or validation got 401/403).
     * @param stored the session currently on disk, or null when none is stored or storage has not been read yet.
     */
    fun reduce(status: SessionStatus, rejected: Boolean, stored: StoredAccount?): AuthSessionState {
        val email = (status as? SessionStatus.Authenticated)?.session?.user?.email ?: stored?.email.orEmpty()
        return when {
            rejected -> AuthSessionState.Rejected(email)
            status is SessionStatus.Authenticated -> AuthSessionState.SignedIn(email)
            // Offline or server 5xx while refreshing: the SDK keeps the session and retries; it stays usable here.
            status is SessionStatus.RefreshFailure -> AuthSessionState.SignedIn(email)
            status is SessionStatus.NotAuthenticated -> AuthSessionState.SignedOut
            // Initializing: the SDK is loading or refreshing (it stays here while offline with an aging token, and
            // again whenever the app goes to the background). A stored session means the user is signed in.
            stored != null -> AuthSessionState.SignedIn(email)
            else -> AuthSessionState.Loading
        }
    }
}
