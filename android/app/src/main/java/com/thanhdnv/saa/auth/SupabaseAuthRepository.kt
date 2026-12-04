package com.thanhdnv.saa.auth

import android.util.Log
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.exceptions.RestException
import java.io.IOException
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * [AuthRepository] over supabase-kt. [sessionManager] must be the one installed in [auth], so that SDK-initiated
 * deletes are blocked (rejection survives an app kill) and only this class deletes, inside allowDeletion.
 */
class SupabaseAuthRepository(
    private val auth: Auth,
    private val sessionManager: DeferredDeleteSessionManager,
    private val idTokenProvider: GoogleIdTokenProvider,
    scope: CoroutineScope,
    private val sessionReadyWait: Duration = SESSION_READY_WAIT,
) : AuthRepository {
    private val rejectedByValidation = MutableStateFlow(false)

    /**
     * Serialises the session transitions: sign-in, validation, logout, OK on the expired dialog. A validation verdict
     * therefore always lands on the session it checked. Logout and OK first cancel a validation still waiting for the
     * server, so its late answer (about a session being ended) is dropped instead of flagging whatever comes next.
     */
    private val transitions = Mutex()

    /** The validation currently talking to the server; read outside [transitions] only to cancel it. */
    @Volatile
    private var validation: Job? = null

    override val sessionState: StateFlow<AuthSessionState> = combine(
        auth.sessionStatus,
        sessionManager.deletionBlocked,
        rejectedByValidation,
        sessionManager.storedAccount,
    ) { status, deletionBlocked, rejected, stored ->
        SessionStateReducer.reduce(status, deletionBlocked || rejected, stored)
    }.stateIn(scope, SharingStarted.Eagerly, AuthSessionState.Loading)

    override suspend fun signInWithGoogle(idToken: String, rawNonce: String): SignInResult = transitions.withLock {
        try {
            auth.signInWith(IDToken) {
                this.idToken = idToken
                provider = Google
                nonce = rawNonce
            }
            SignInResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val type = SignInFailureClassifier.errorType(e)
            Log.w(TAG, "Sign-in exchange failed: ${e.describe()} -> $type")
            SignInResult.Failure(type)
        }
    }

    override suspend fun validateSession() {
        transitions.withLock {
            coroutineScope {
                // A child job, so that logout cancels this check only, never the caller. Published before it starts:
                // a logout arriving the moment it begins can always cancel it.
                val job = launch(start = CoroutineStart.LAZY) { validateCurrentSession() }
                validation = job
                job.start()
                job.join()
                validation = null
            }
        }
    }

    /**
     * Ready only once Authenticated. In any other status (still loading past the bound, no session, refresh failed)
     * the request could not carry a valid user token, so it is not sent at all.
     */
    override suspend fun awaitSessionReady(): Boolean =
        awaitInitialized(sessionReadyWait) is SessionStatus.Authenticated

    private suspend fun validateCurrentSession() {
        // Already rejected (e.g. both Home blocks got a 401 and this check queued behind the first): the verdict stands
        // until OK on the dialog or logout clears it, so the server is not asked again.
        if (rejectedByValidation.value) return
        // Right after the app returns to the foreground the SDK reloads the session; wait for it briefly. Still
        // initializing after that means it is refreshing (likely offline): the refresh itself is the server check.
        val status = awaitInitialized(INITIALIZATION_WAIT)
        val session = (status as? SessionStatus.Authenticated)?.session ?: return
        // An expired access token is refused for its age, not because the session was revoked; refresh decides.
        if (session.expiresAt <= Clock.System.now()) return
        if (serverRejectsSession()) rejectedByValidation.value = true
    }

    /** True only when the server refused the session itself; offline, timeouts and server faults are not a verdict. */
    private suspend fun serverRejectsSession(): Boolean {
        try {
            auth.retrieveUserForCurrentSession(updateSession = true)
            return false
        } catch (e: CancellationException) {
            throw e
        } catch (e: RestException) {
            if (SessionRejectionRules.isRevocation(e)) return true
            if (!SessionRejectionRules.isAccessTokenRefused(e)) return keepSession(e)
            // The access token was refused, maybe only for its age (device clock behind the server, or it expired in
            // flight): the refresh token decides.
        } catch (e: IOException) {
            return false // Offline or timed out: stay signed in silently and check again on the next foreground.
        } catch (e: Exception) {
            return keepSession(e)
        }
        return try {
            auth.refreshCurrentSession()
            false
        } catch (e: CancellationException) {
            throw e
        } catch (e: RestException) {
            SessionRejectionRules.isRevocation(e) || SessionRejectionRules.isRefreshRefused(e) || keepSession(e)
        } catch (e: IOException) {
            false
        } catch (e: Exception) {
            keepSession(e)
        }
    }

    /** The SDK status once it has left Initializing, or null when it is still there after [wait]. */
    private suspend fun awaitInitialized(wait: Duration): SessionStatus? = withTimeoutOrNull(wait) {
        auth.sessionStatus.first { it !is SessionStatus.Initializing }
    }

    private fun keepSession(e: Exception): Boolean {
        Log.w(TAG, "Session validation failed: ${e.describe()}; keeping the session")
        return false
    }

    override suspend fun signOut() {
        validation?.cancel()
        transitions.withLock {
            sessionManager.allowDeletion {
                try {
                    auth.signOut()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // D007: logout always ends the session on this device, even when the server cannot be told.
                    Log.w(TAG, "Server sign-out failed: ${e.describe()}; clearing the local session")
                    auth.clearSession()
                }
            }
            rejectedByValidation.value = false
        }
        idTokenProvider.clearCredentialState()
    }

    override suspend fun acknowledgeSessionRejection() {
        validation?.cancel()
        transitions.withLock {
            // Clear first, then drop the flag: the other order would briefly report SignedIn.
            sessionManager.allowDeletion { auth.clearSession() }
            rejectedByValidation.value = false
        }
    }

    /** Exception class and HTTP status only: messages can carry server text or request details. */
    private fun Exception.describe() =
        if (this is RestException) "${javaClass.simpleName}(HTTP $statusCode)" else javaClass.simpleName

    internal companion object {
        private const val TAG = "SupabaseAuthRepository"

        /** How long the foreground check waits for the SDK to reload the session before giving up silently. */
        private val INITIALIZATION_WAIT = 10.seconds

        /**
         * How long a data load waits for the session (cold start: the SDK writes it back through the Keystore first).
         * Past this the load fails with the popup instead of holding the spinner, e.g. offline with an expired token.
         */
        val SESSION_READY_WAIT = 3.seconds
    }
}
