package com.thanhdnv.saa.auth

import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserSession
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The gate before every data request (`awaitSessionReady`), on the real client, in virtual time. A request may leave
 * only once the SDK holds an authenticated session: sent earlier it carries the publishable key and RLS answers
 * `200 []`. The SDK reaching the session in the middle of the wait is covered in real time by
 * ColdStartContentRequestTest.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SupabaseAuthRepositoryReadyTest {
    private val goTrue = FakeGoTrue()
    private val stacks = mutableListOf<AuthStack>()

    @After
    fun tearDown() = runBlocking { stacks.forEach { it.close() } }

    @Test
    fun `still loading after the bound - not ready, answered at the bound without throwing`() = runTest {
        val stack = startApp(StorageThatNeverAnswers)

        val ready = stack.repository.awaitSessionReady()

        assertFalse(ready)
        assertEquals("its own bound, not the foreground check's 10 s", BOUND.inWholeMilliseconds, currentTime)
        assertTrue(stack.client.auth.sessionStatus.value is SessionStatus.Initializing)
    }

    @Test
    fun `an authenticated session is ready at once`() = runTest {
        val stack = startApp(InMemorySessionStore(sampleSession()))
        stack.awaitStatus<SessionStatus.Authenticated>()

        assertTrue(stack.repository.awaitSessionReady())
        assertEquals(0L, currentTime)
    }

    @Test
    fun `no session is not ready, at once`() = runTest {
        val stack = startApp(InMemorySessionStore())
        stack.awaitStatus<SessionStatus.NotAuthenticated>()

        assertFalse(stack.repository.awaitSessionReady())
        assertEquals(0L, currentTime)
    }

    @Test
    fun `a load cancelled while it waits is cancelled, not answered`() = runTest {
        val stack = startApp(StorageThatNeverAnswers)
        var outcome: Any? = null
        val load = launch {
            outcome = try {
                stack.repository.awaitSessionReady()
            } catch (e: CancellationException) {
                e
            }
        }
        advanceTimeBy(BOUND / 2)

        load.cancel() // sign-out, or a newer load replacing this one
        load.join()

        assertTrue("got $outcome", outcome is CancellationException)
    }

    private fun startApp(storage: SessionManager) =
        AuthStack(storage, goTrue, sessionReadyWait = BOUND).also { stacks += it }

    /** Waits in real time: the SDK reads storage on its own threads. */
    private suspend inline fun <reified S : SessionStatus> AuthStack.awaitStatus() {
        withContext(Dispatchers.Default) { withTimeout(5.seconds) { client.auth.sessionStatus.first { it is S } } }
    }

    /** Storage that never answers the load, so the SDK stays Initializing (in the app: refreshing offline). */
    private object StorageThatNeverAnswers : SessionManager {
        override suspend fun saveSession(session: UserSession) = Unit

        override suspend fun loadSession(): UserSession = awaitCancellation()

        override suspend fun deleteSession() = Unit
    }

    private companion object {
        /** Neither the production bound nor the foreground check's, so the test sees which one applies. */
        val BOUND = 2.seconds
    }
}
