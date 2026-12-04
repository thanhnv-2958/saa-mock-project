package com.thanhdnv.saa.auth

import android.content.Context
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

/** Account picker stand-in: records the hashed nonces it was given; [pending] holds the picker open. */
internal class FakeIdTokenProvider : GoogleIdTokenProvider {
    var calls = 0
    var failure: Exception? = null
    var pending: CompletableDeferred<String>? = null
    val hashedNonces = mutableListOf<String>()

    override suspend fun getIdToken(activityContext: Context, hashedNonce: String): String {
        calls++
        hashedNonces += hashedNonce
        failure?.let { throw it }
        return pending?.await() ?: "google-id-token"
    }

    override suspend fun clearCredentialState() = Unit
}

/** Sign-in side of [AuthRepository] for the Login ViewModel; session calls are no-ops. */
internal class FakeAuthRepository : AuthRepository {
    var result: SignInResult = SignInResult.Success
    val idTokens = mutableListOf<String>()
    val rawNonces = mutableListOf<String>()

    /** Like the real repository, a successful exchange signs the session in. */
    override val sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.SignedOut)

    override suspend fun signInWithGoogle(idToken: String, rawNonce: String): SignInResult {
        idTokens += idToken
        rawNonces += rawNonce
        if (result == SignInResult.Success) sessionState.value = AuthSessionState.SignedIn(SUNNER_EMAIL)
        return result
    }

    override suspend fun validateSession() = Unit

    override suspend fun awaitSessionReady() = true

    override suspend fun signOut() = Unit

    override suspend fun acknowledgeSessionRejection() = Unit
}
