package com.thanhdnv.saa.auth

import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.coroutines.CoroutineContext
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * A foreground validation still waiting for the server when the session it checks is ended or replaced. Its answer
 * is about a session that no longer exists and must change nothing. The late answer is `session_not_found`: what
 * GoTrue returns for the access token of a session that logout has just revoked.
 */
class SupabaseAuthRepositoryStaleValidationTest {
    private val store = InMemorySessionStore()
    private val goTrue = FakeGoTrue()
    private val stacks = mutableListOf<AuthStack>()
    private val lateAnswer = CompletableDeferred<Unit>()

    @After
    fun tearDown() = runBlocking { stacks.forEach { it.close() } }

    @Test
    fun `validation in flight, logout completes, then the late rejection arrives - stays signed out, no dialog`() =
        runBlocking {
            val stack = launchWithValidationAnsweredLate()
            val validation = launch(Dispatchers.Default) { stack.repository.validateSession() }
            goTrue.awaitCalls(GoTrueRoute.USER)

            stack.repository.signOut()
            stack.awaitState(AuthSessionState.SignedOut)
            lateAnswer.complete(Unit)
            validation.join()

            stack.assertStays(AuthSessionState.SignedOut)
            assertNull(store.stored)
        }

    @Test
    fun `validation in flight, logout and a new sign-in complete, then the late rejection arrives - new one kept`() =
        runBlocking {
            val stack = launchWithValidationAnsweredLate()
            goTrue.routes[GoTrueRoute.ID_TOKEN] = jsonResponse(HttpStatusCode.OK, SECOND_SESSION)
            val validation = launch(Dispatchers.Default) { stack.repository.validateSession() }
            goTrue.awaitCalls(GoTrueRoute.USER)

            stack.repository.signOut()
            stack.awaitState(AuthSessionState.SignedOut)
            assertEquals(SignInResult.Success, stack.repository.signInWithGoogle("google-id-token", "raw-nonce"))
            stack.awaitState(AuthSessionState.SignedIn(SECOND_EMAIL))
            lateAnswer.complete(Unit)
            validation.join()

            stack.assertStays(AuthSessionState.SignedIn(SECOND_EMAIL))
            assertEquals("second-access-token", store.stored?.accessToken)
            assertEquals(1, store.deleteCalls) // logout only
        }

    @Test
    fun `logout in the instant a validation starts still cancels it - logout never waits for the server`() =
        runBlocking {
            // Everything up to the GET /user handler runs in place, so the handler executes inside validateSession's
            // launch {}, before that call has returned: the narrowest moment a logout can arrive.
            goTrue.engineDispatcher = InPlaceDispatcher
            var logout: Job? = null
            lateinit var stack: AuthStack
            store.stored = sampleSession()
            goTrue.routes[GoTrueRoute.LOGOUT] = jsonResponse(HttpStatusCode.NoContent, "")
            goTrue.routes[GoTrueRoute.USER] = {
                logout = launch(Dispatchers.Default, CoroutineStart.UNDISPATCHED) { stack.repository.signOut() }
                lateAnswer.await()
                respond(GoTrueBody.SESSION_NOT_FOUND, HttpStatusCode.Forbidden, JSON_HEADERS)
            }
            stack = AuthStack(store, goTrue).also {
                stacks += it
                it.awaitState(AuthSessionState.SignedIn(SUNNER_EMAIL))
            }
            val validation = launch(InPlaceDispatcher) { stack.repository.validateSession() }

            withTimeout(2.seconds) { checkNotNull(logout).join() } // the check was cancelled, not waited for
            stack.awaitState(AuthSessionState.SignedOut)
            lateAnswer.complete(Unit)
            validation.join()
            stack.assertStays(AuthSessionState.SignedOut)
        }

    /** Runs every block at once on the calling thread; unlike Dispatchers.Unconfined, nested launches too. */
    private object InPlaceDispatcher : CoroutineDispatcher() {
        override fun dispatch(context: CoroutineContext, block: Runnable) = block.run()
    }

    /** Signed in with [sampleSession]; GET /user answers `session_not_found` once [lateAnswer] completes. */
    private suspend fun launchWithValidationAnsweredLate(): AuthStack {
        store.stored = sampleSession()
        goTrue.routes[GoTrueRoute.LOGOUT] = jsonResponse(HttpStatusCode.NoContent, "")
        goTrue.routes[GoTrueRoute.USER] = {
            lateAnswer.await()
            respond(GoTrueBody.SESSION_NOT_FOUND, HttpStatusCode.Forbidden, JSON_HEADERS)
        }
        return AuthStack(store, goTrue).also {
            stacks += it
            it.awaitState(AuthSessionState.SignedIn(SUNNER_EMAIL))
        }
    }

    private companion object {
        val JSON_HEADERS = headersOf(HttpHeaders.ContentType, "application/json")
        const val SECOND_EMAIL = "second.sunner@sun-asterisk.com"
        const val SECOND_SESSION = """{"access_token":"second-access-token","token_type":"bearer","expires_in":3600,
            "expires_at":1893456000,"refresh_token":"second-refresh-token",
            "user":{"id":"user-2","aud":"authenticated","role":"authenticated","email":"$SECOND_EMAIL"}}"""
    }
}
