package com.thanhdnv.saa.auth

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.ktor.http.HttpStatusCode
import java.io.IOException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Stored-session lifecycle: launch, rejection that survives an app kill, acknowledgement. */
class SupabaseAuthRepositorySessionTest {
    private val store = InMemorySessionStore()
    private val goTrue = FakeGoTrue()
    private val stacks = mutableListOf<AuthStack>()

    @After
    fun tearDown() = runBlocking { stacks.forEach { it.close() } }

    @Test
    fun `app killed while rejected - next launch is signed in, then rejected again by the server`() = runBlocking {
        store.stored = sampleSession()
        goTrue.routes[GoTrueRoute.USER] = jsonResponse(HttpStatusCode.Forbidden, GoTrueBody.SESSION_NOT_FOUND)
        val beforeKill = launch()
        beforeKill.repository.validateSession()
        beforeKill.awaitState(AuthSessionState.Rejected(SUNNER_EMAIL))
        beforeKill.close() // killed while the dialog shows: OK never tapped

        val afterRestart = launch() // launch() awaits SignedIn: Home on launch

        afterRestart.repository.validateSession()
        afterRestart.awaitState(AuthSessionState.Rejected(SUNNER_EMAIL))
        assertNotNull(store.stored)
    }

    @Test
    fun `acknowledging the rejection clears storage and signs out`() = runBlocking {
        store.stored = sampleSession()
        goTrue.routes[GoTrueRoute.USER] = jsonResponse(HttpStatusCode.Forbidden, GoTrueBody.BAD_JWT)
        goTrue.routes[GoTrueRoute.REFRESH] = jsonResponse(HttpStatusCode.BadRequest, GoTrueBody.REFRESH_REJECTED)
        val stack = launch()
        stack.repository.validateSession()
        stack.awaitState(AuthSessionState.Rejected(SUNNER_EMAIL))

        stack.repository.acknowledgeSessionRejection()

        stack.awaitState(AuthSessionState.SignedOut)
        assertNull(store.stored)
    }

    @Test
    fun `refresh rejected at launch - SDK delete is blocked, session rejected but still stored`() = runBlocking {
        store.stored = sampleSession(expiresAt = Clock.System.now() - 1.minutes)
        goTrue.routes[GoTrueRoute.REFRESH] = jsonResponse(HttpStatusCode.BadRequest, GoTrueBody.REFRESH_REJECTED)
        val stack = AuthStack(store, goTrue).also { stacks += it }

        stack.awaitState(AuthSessionState.Rejected(SUNNER_EMAIL))
        assertNotNull(store.stored)
        assertEquals(0, store.deleteCalls)

        stack.repository.acknowledgeSessionRejection()

        stack.awaitState(AuthSessionState.SignedOut)
        assertNull(store.stored)
    }

    @Test
    fun `expired session at an offline launch stays signed in`() = runBlocking {
        store.stored = sampleSession(expiresAt = Clock.System.now() - 1.minutes)
        goTrue.routes[GoTrueRoute.REFRESH] = failWith(IOException("offline"))
        val stack = AuthStack(store, goTrue).also { stacks += it }

        withTimeout(5.seconds) { stack.client.auth.sessionStatus.first { it is SessionStatus.RefreshFailure } }

        stack.awaitState(AuthSessionState.SignedIn(SUNNER_EMAIL))
        assertNotNull(store.stored)
    }

    @Test
    fun `no stored session at launch is signed out`() = runBlocking {
        val stack = AuthStack(store, goTrue).also { stacks += it }

        stack.awaitState(AuthSessionState.SignedOut)
    }

    private suspend fun launch() = AuthStack(store, goTrue).also {
        stacks += it
        it.awaitState(AuthSessionState.SignedIn(SUNNER_EMAIL))
    }
}
