package com.thanhdnv.saa.auth

import android.util.Log
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.exception.NoSessionFoundException
import io.github.jan.supabase.auth.user.UserSession
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** The account of the session currently on disk. */
data class StoredAccount(val email: String)

/**
 * Keeps the stored session until the app decides to drop it.
 *
 * supabase-kt deletes the stored session on its own when the server refuses it (refresh 4xx, `session_not_found`).
 * The confirmed rule is different: the session stays on disk until the user taps OK on the session-expired dialog
 * or logs out, so an app kill in between shows the dialog again on the next launch. Any delete outside
 * [allowDeletion] is therefore skipped and reported through [deletionBlocked] (the server rejected the session).
 */
class DeferredDeleteSessionManager(private val delegate: SessionManager) : SessionManager {
    private val _deletionBlocked = MutableStateFlow(false)
    private val _storedAccount = MutableStateFlow<StoredAccount?>(null)

    /** True after the SDK tried to delete the session itself; reset by a delete inside [allowDeletion]. */
    val deletionBlocked: StateFlow<Boolean> = _deletionBlocked.asStateFlow()

    /** What is on disk as far as this manager has seen; null when nothing is stored or nothing was read yet. */
    val storedAccount: StateFlow<StoredAccount?> = _storedAccount.asStateFlow()

    /** Runs [block] with permission to delete. The permission lives in the coroutine context, so it never leaks to
     *  SDK work launched elsewhere at the same time. */
    suspend fun <T> allowDeletion(block: suspend () -> T): T = withContext(DeletionAllowed) { block() }

    override suspend fun saveSession(session: UserSession) {
        delegate.saveSession(session)
        _storedAccount.value = session.toStoredAccount()
    }

    /**
     * Storage that cannot answer right now (e.g. the Keystore is busy) leaves the session unknown, not absent: saying
     * "no session" at once would show Login as if the user had logged out. So the load is asked again with backoff
     * while the SDK stays initializing and the app keeps its splash. After [LOAD_ATTEMPTS] (about 8 s of waiting) it
     * gives up for this run and reports no session, so the user reaches Login instead of a splash that never ends.
     * Nothing is deleted: after a longer outage the next launch still finds the session.
     */
    override suspend fun loadSession(): UserSession {
        var retryDelay = FIRST_RETRY_DELAY
        repeat(LOAD_ATTEMPTS) { attempt ->
            try {
                return delegate.loadSession().also { _storedAccount.value = it.toStoredAccount() }
            } catch (e: NoSessionFoundException) {
                _storedAccount.value = null
                throw e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Stored session cannot be read now (${e.javaClass.simpleName}), attempt ${attempt + 1}")
                if (attempt < LOAD_ATTEMPTS - 1) {
                    delay(retryDelay)
                    retryDelay = (retryDelay * 2).coerceAtMost(MAX_RETRY_DELAY)
                }
            }
        }
        Log.w(TAG, "Stored session still unreadable; continuing signed out and keeping it for the next launch")
        _storedAccount.value = null
        throw NoSessionFoundException()
    }

    override suspend fun deleteSession() {
        if (currentCoroutineContext()[DeletionAllowed.Key] == null) {
            _deletionBlocked.value = true
            return
        }
        delegate.deleteSession()
        _storedAccount.value = null
        _deletionBlocked.value = false
    }

    private fun UserSession.toStoredAccount() = StoredAccount(user?.email.orEmpty())

    private object DeletionAllowed : AbstractCoroutineContextElement(Key) {
        object Key : CoroutineContext.Key<DeletionAllowed>
    }

    private companion object {
        const val TAG = "DeferredDeleteSession"
        /** Waits 0.25 + 0.5 + 1 + 2 + 4 s between them: rides out a busy Keystore, and stays a splash, not a hang. */
        const val LOAD_ATTEMPTS = 6
        val FIRST_RETRY_DELAY = 250.milliseconds
        val MAX_RETRY_DELAY = 5.seconds
    }
}
