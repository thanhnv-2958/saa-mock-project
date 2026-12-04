package com.thanhdnv.saa.ui.navigation

import com.thanhdnv.saa.auth.AuthRepository
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.auth.SignInResult
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Session-side [AuthRepository] for root tests on a device. Sign-out and acknowledgement end the session like the
 * real repository; validation changes nothing (offline). Counters are read from the instrumentation thread.
 */
internal class FakeSessionAuthRepository(initial: AuthSessionState) : AuthRepository {
    override val sessionState = MutableStateFlow(initial)

    val validateCalls = AtomicInteger()
    val signOutCalls = AtomicInteger()
    val acknowledgeCalls = AtomicInteger()

    override suspend fun signInWithGoogle(idToken: String, rawNonce: String): SignInResult =
        throw UnsupportedOperationException("Sign-in is not part of the root switch")

    override suspend fun validateSession() {
        validateCalls.incrementAndGet()
    }

    override suspend fun awaitSessionReady() = true

    override suspend fun signOut() {
        signOutCalls.incrementAndGet()
        sessionState.value = AuthSessionState.SignedOut
    }

    override suspend fun acknowledgeSessionRejection() {
        acknowledgeCalls.incrementAndGet()
        sessionState.value = AuthSessionState.SignedOut
    }
}
