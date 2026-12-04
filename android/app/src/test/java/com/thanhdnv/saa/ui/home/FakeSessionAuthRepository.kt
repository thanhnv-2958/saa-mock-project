package com.thanhdnv.saa.ui.home

import com.thanhdnv.saa.auth.AuthRepository
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.auth.SignInResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Session-side [AuthRepository] for Home and root tests. Sign-out and acknowledgement end the session like the real
 * repository; [validationOutcome] stands in for the server answer (null = offline/timeout: nothing changes).
 */
internal class FakeSessionAuthRepository(initial: AuthSessionState) : AuthRepository {
    override val sessionState = MutableStateFlow(initial)

    var validationOutcome: AuthSessionState? = null

    /** When set, sign-out and acknowledgement stay in flight until it completes. */
    var inFlight: CompletableDeferred<Unit>? = null

    /** When set, sign-out throws it, like a storage failure the real repository did not absorb. */
    var signOutFailure: Throwable? = null

    /**
     * When set, [awaitSessionReady] waits for it like the SDK still loading the session, then answers its value
     * (false: still loading after the bound, or no session). Unset: the session is ready at once.
     */
    var readyGate: CompletableDeferred<Boolean>? = null

    var validateCalls = 0
        private set
    var signOutCalls = 0
        private set
    var acknowledgeCalls = 0
        private set

    override suspend fun signInWithGoogle(idToken: String, rawNonce: String): SignInResult =
        throw UnsupportedOperationException("Sign-in is not part of Home")

    override suspend fun validateSession() {
        validateCalls++
        validationOutcome?.let { sessionState.value = it }
    }

    override suspend fun awaitSessionReady(): Boolean = readyGate?.await() ?: true

    override suspend fun signOut() {
        signOutCalls++
        inFlight?.await()
        signOutFailure?.let { throw it }
        sessionState.value = AuthSessionState.SignedOut
    }

    override suspend fun acknowledgeSessionRejection() {
        acknowledgeCalls++
        inFlight?.await()
        sessionState.value = AuthSessionState.SignedOut
    }
}
