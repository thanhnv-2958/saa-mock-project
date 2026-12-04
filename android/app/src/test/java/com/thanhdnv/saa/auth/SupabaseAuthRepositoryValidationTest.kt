package com.thanhdnv.saa.auth

import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.http.HttpStatusCode
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** Foreground server check of a stored session: what the server says, and what the app concludes from it. */
class SupabaseAuthRepositoryValidationTest {
    private val store = InMemorySessionStore()
    private val goTrue = FakeGoTrue()
    private val stacks = mutableListOf<AuthStack>()

    @After
    fun tearDown() = runBlocking { stacks.forEach { it.close() } }

    @Test
    fun `401 or 403 followed by a refused refresh rejects the session and keeps it stored`() = runBlocking {
        listOf(
            jsonResponse(HttpStatusCode.Unauthorized, GoTrueBody.UNAUTHORIZED),
            jsonResponse(HttpStatusCode.Forbidden, GoTrueBody.BAD_JWT),
        ).forEach { response ->
            store.stored = sampleSession()
            goTrue.routes[GoTrueRoute.USER] = response
            goTrue.routes[GoTrueRoute.REFRESH] = jsonResponse(HttpStatusCode.BadRequest, GoTrueBody.REFRESH_REJECTED)
            val stack = launch()

            stack.repository.validateSession()

            stack.awaitState(AuthSessionState.Rejected(SUNNER_EMAIL))
            assertNotNull(store.stored)
            assertEquals(0, store.deleteCalls)
            stack.close()
        }
        assertEquals(2, goTrue.calls(GoTrueRoute.REFRESH))
    }

    @Test
    fun `unambiguous revocation rejects the session without trying a refresh`() = runBlocking {
        listOf(GoTrueBody.SESSION_NOT_FOUND, GoTrueBody.USER_BANNED).forEach { body ->
            store.stored = sampleSession()
            goTrue.routes[GoTrueRoute.USER] = jsonResponse(HttpStatusCode.Forbidden, body)
            val stack = launch()

            stack.repository.validateSession()

            stack.awaitState(AuthSessionState.Rejected(SUNNER_EMAIL))
            assertNotNull(store.stored)
            assertEquals(0, store.deleteCalls) // session_not_found also makes the SDK try to delete: blocked
            stack.close()
        }
        assertEquals(0, goTrue.calls(GoTrueRoute.REFRESH))
    }

    @Test
    fun `a session already rejected is not checked with the server again`() = runBlocking {
        // Both Home blocks got a 401 at once: the second check queued behind the first and must keep its verdict.
        store.stored = sampleSession()
        goTrue.routes[GoTrueRoute.USER] = jsonResponse(HttpStatusCode.Unauthorized, GoTrueBody.UNAUTHORIZED)
        goTrue.routes[GoTrueRoute.REFRESH] = jsonResponse(HttpStatusCode.BadRequest, GoTrueBody.REFRESH_REJECTED)
        val stack = launch()
        stack.repository.validateSession()
        stack.awaitState(AuthSessionState.Rejected(SUNNER_EMAIL))

        stack.repository.validateSession()

        assertEquals(1, goTrue.calls(GoTrueRoute.USER))
        assertEquals(1, goTrue.calls(GoTrueRoute.REFRESH))
        stack.assertStays(AuthSessionState.Rejected(SUNNER_EMAIL))
    }

    @Test
    fun `bad_jwt with a valid refresh token stays signed in and the session is refreshed`() = runBlocking {
        // Device clock behind the server, or the token expired in flight: GoTrue says bad_jwt, local says valid.
        store.stored = sampleSession()
        goTrue.routes[GoTrueRoute.USER] = jsonResponse(HttpStatusCode.Forbidden, GoTrueBody.BAD_JWT)
        goTrue.routes[GoTrueRoute.REFRESH] = jsonResponse(HttpStatusCode.OK, GoTrueBody.SESSION)
        val stack = launch()

        stack.repository.validateSession()

        stack.assertStays(AuthSessionState.SignedIn(SUNNER_EMAIL))
        assertEquals(1, goTrue.calls(GoTrueRoute.REFRESH))
        assertEquals("server-access-token", store.stored?.accessToken)
    }

    @Test
    fun `bad_jwt then a refresh that is offline, times out, is rate limited or fails on the server changes nothing`() =
        runBlocking {
            store.stored = sampleSession()
            goTrue.routes[GoTrueRoute.USER] = jsonResponse(HttpStatusCode.Forbidden, GoTrueBody.BAD_JWT)
            val stack = launch()
            listOf(
                failWith(IOException("offline")),
                failWith(HttpRequestTimeoutException("http://supabase.test/auth/v1/token", 10_000)),
                jsonResponse(HttpStatusCode.TooManyRequests, GoTrueBody.RATE_LIMITED),
                jsonResponse(HttpStatusCode.InternalServerError, GoTrueBody.SERVER_ERROR),
            ).forEach { refresh ->
                goTrue.routes[GoTrueRoute.REFRESH] = refresh

                stack.repository.validateSession()

                stack.assertStays(AuthSessionState.SignedIn(SUNNER_EMAIL))
            }
            assertEquals(4, goTrue.calls(GoTrueRoute.REFRESH))
            assertEquals("access-token-123", store.stored?.accessToken)
        }

    @Test
    fun `validation offline or timing out changes nothing`() = runBlocking {
        store.stored = sampleSession()
        val stack = launch()
        listOf(IOException("offline"), HttpRequestTimeoutException("http://supabase.test/auth/v1/user", 10_000))
            .forEach { error ->
                goTrue.routes[GoTrueRoute.USER] = failWith(error)

                stack.repository.validateSession()

                stack.assertStays(AuthSessionState.SignedIn(SUNNER_EMAIL))
            }
        assertEquals(2, goTrue.calls(GoTrueRoute.USER))
        assertNotNull(store.stored)
    }

    @Test
    fun `validation success keeps the user signed in`() = runBlocking {
        store.stored = sampleSession()
        goTrue.routes[GoTrueRoute.USER] = jsonResponse(HttpStatusCode.OK, GoTrueBody.USER)
        val stack = launch()

        stack.repository.validateSession()

        assertEquals(1, goTrue.calls(GoTrueRoute.USER))
        stack.assertStays(AuthSessionState.SignedIn(SUNNER_EMAIL))
    }

    private suspend fun launch() = AuthStack(store, goTrue).also {
        stacks += it
        it.awaitState(AuthSessionState.SignedIn(SUNNER_EMAIL))
    }
}
