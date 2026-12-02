package com.thanhdnv.saa.auth

import io.github.jan.supabase.auth.status.RefreshFailureCause
import io.github.jan.supabase.auth.status.SessionStatus
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionStateReducerTest {
    private val stored = StoredAccount(SUNNER_EMAIL)
    private val authenticated = SessionStatus.Authenticated(sampleSession())
    private val refreshFailure = SessionStatus.RefreshFailure(RefreshFailureCause.NetworkError(IOException("offline")))

    @Test
    fun `initializing with nothing read from storage is loading`() {
        assertEquals(AuthSessionState.Loading, reduce(SessionStatus.Initializing, stored = null))
    }

    @Test
    fun `initializing with a stored session is signed in (SDK still refreshing, e g offline)`() {
        assertEquals(AuthSessionState.SignedIn(SUNNER_EMAIL), reduce(SessionStatus.Initializing, stored = stored))
    }

    @Test
    fun `authenticated is signed in with the session email`() {
        assertEquals(AuthSessionState.SignedIn(SUNNER_EMAIL), reduce(authenticated, stored = null))
    }

    @Test
    fun `refresh failure (offline or 5xx) keeps the stored session signed in`() {
        assertEquals(AuthSessionState.SignedIn(SUNNER_EMAIL), reduce(refreshFailure, stored = stored))
    }

    @Test
    fun `not authenticated is signed out`() {
        assertEquals(AuthSessionState.SignedOut, reduce(SessionStatus.NotAuthenticated(isSignOut = true), stored = null))
    }

    @Test
    fun `rejected wins over every SDK status and keeps the email`() {
        listOf(SessionStatus.Initializing, authenticated, refreshFailure, SessionStatus.NotAuthenticated(true))
            .forEach { status ->
                assertEquals(status.toString(), AuthSessionState.Rejected(SUNNER_EMAIL), reduce(status, true, stored))
            }
    }

    private fun reduce(status: SessionStatus, rejected: Boolean = false, stored: StoredAccount?) =
        SessionStateReducer.reduce(status, rejected, stored)
}
