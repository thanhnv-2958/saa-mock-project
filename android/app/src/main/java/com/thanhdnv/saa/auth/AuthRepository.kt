package com.thanhdnv.saa.auth

import kotlinx.coroutines.flow.StateFlow

/** Session state as the app sees it. Consumed by the launch gate and Home (phase 06). */
sealed interface AuthSessionState {
    /** The stored session has not been read yet. */
    data object Loading : AuthSessionState

    data object SignedOut : AuthSessionState

    /** A session exists on this device. It may be in use offline; the server has not rejected it. */
    data class SignedIn(val email: String) : AuthSessionState

    /**
     * The server rejected the stored session (revoked or expired). The session stays in storage until
     * [AuthRepository.acknowledgeSessionRejection], so an app kill before that re-detects it on the next launch.
     */
    data class Rejected(val email: String) : AuthSessionState
}

/** Why a sign-in failed. The UI maps each type to localized text; no strings live below the UI. */
enum class SignInErrorType { Network, Generic }

sealed interface SignInResult {
    data object Success : SignInResult

    data class Failure(val type: SignInErrorType) : SignInResult
}

interface AuthRepository {
    val sessionState: StateFlow<AuthSessionState>

    /** Exchanges a Google ID token for a Supabase session. Never throws except for coroutine cancellation. */
    suspend fun signInWithGoogle(idToken: String, rawNonce: String): SignInResult

    /**
     * Asks the server whether the current session is still valid. The state moves to [AuthSessionState.Rejected]
     * only when the server names the session as revoked (e.g. `session_not_found`, `user_banned`), or refuses the
     * access token (401/403) and then refuses the refresh token too (4xx other than 408/429). A refused access token
     * with a working refresh token just refreshes the session. Offline, timeouts and server faults change nothing.
     * Never throws except for coroutine cancellation.
     */
    suspend fun validateSession()

    /**
     * Waits, for a bounded time, until the client holds the stored session, and answers whether a data request may go
     * out. [sessionState] already reports SignedIn while the SDK is still loading that session, and a request sent then
     * carries no user token (PostgREST answers it as anon: `200 []`, read as real data). Call it before each data
     * request and send the request only on true. True once the client holds an authenticated session; false at once
     * when it holds none (signed out, refresh failed), and false when it is still loading after a few seconds (e.g.
     * refreshing offline). Never throws except for coroutine cancellation.
     */
    suspend fun awaitSessionReady(): Boolean

    /** Ends the session on the server when reachable and always on this device (offline included). */
    suspend fun signOut()

    /** Called after the user taps OK on the session-expired dialog: clears the stored session. */
    suspend fun acknowledgeSessionRejection()
}
