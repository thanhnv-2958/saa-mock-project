package com.thanhdnv.saa.auth

import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.http.HttpStatusCode
import java.io.IOException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Sign-in exchange and logout over a real supabase-kt client; GoTrue is a Ktor MockEngine. */
class SupabaseAuthRepositoryTest {
    private val store = InMemorySessionStore()
    private val goTrue = FakeGoTrue()
    private val stacks = mutableListOf<AuthStack>()

    @After
    fun tearDown() = runBlocking { stacks.forEach { it.close() } }

    @Test
    fun `token exchange succeeds - session saved and signed in`() = runBlocking {
        goTrue.routes[GoTrueRoute.ID_TOKEN] = jsonResponse(HttpStatusCode.OK, GoTrueBody.SESSION)
        val stack = signedOutStack()

        val result = stack.repository.signInWithGoogle("google-id-token", "raw-nonce")

        assertEquals(SignInResult.Success, result)
        stack.awaitState(AuthSessionState.SignedIn(SUNNER_EMAIL))
        assertEquals("server-access-token", store.stored?.accessToken)
        val body = Json.parseToJsonElement(goTrue.bodyOf(GoTrueRoute.ID_TOKEN)).jsonObject
        assertEquals("google-id-token", body["id_token"]?.jsonPrimitive?.content)
        assertEquals("google", body["provider"]?.jsonPrimitive?.content)
        assertEquals("raw-nonce", body["nonce"]?.jsonPrimitive?.content)
    }

    /** Any Google account may sign in, so no 403 gets its own message: even the old domain-hook refusal is generic. */
    @Test
    fun `server errors, every 403 and malformed responses are generic and nothing is saved`() = runBlocking {
        val stack = signedOutStack()
        listOf(
            jsonResponse(HttpStatusCode.InternalServerError, GoTrueBody.SERVER_ERROR),
            jsonResponse(HttpStatusCode.Forbidden, GoTrueBody.BAD_JWT),
            jsonResponse(HttpStatusCode.Forbidden, GoTrueBody.REMOVED_DOMAIN_HOOK_REJECTION),
            jsonResponse(HttpStatusCode.OK, """{"unexpected":true}"""),
            jsonResponse(HttpStatusCode.OK, "not json"),
        ).forEachIndexed { index, response ->
            goTrue.routes[GoTrueRoute.ID_TOKEN] = response

            val result = stack.repository.signInWithGoogle("google-id-token", "raw-nonce")

            assertEquals("case $index", SignInResult.Failure(SignInErrorType.Generic), result)
        }
        assertNull(store.stored)
        assertEquals(AuthSessionState.SignedOut, stack.repository.sessionState.value)
    }

    @Test
    fun `no connection and timeouts are network errors`() = runBlocking {
        val stack = signedOutStack()
        listOf(
            IOException("Unable to resolve host"),
            HttpRequestTimeoutException("http://supabase.test:54321/auth/v1/token", 10_000),
        ).forEach { error ->
            goTrue.routes[GoTrueRoute.ID_TOKEN] = failWith(error)

            val result = stack.repository.signInWithGoogle("google-id-token", "raw-nonce")

            assertEquals(error.javaClass.simpleName, SignInResult.Failure(SignInErrorType.Network), result)
        }
    }

    @Test
    fun `online logout clears storage and credential state`() = runBlocking {
        goTrue.routes[GoTrueRoute.LOGOUT] = jsonResponse(HttpStatusCode.NoContent, "")
        val stack = signedInStack()

        stack.repository.signOut()

        stack.awaitState(AuthSessionState.SignedOut)
        assertNull(store.stored)
        assertEquals(1, goTrue.calls(GoTrueRoute.LOGOUT))
        assertEquals(1, stack.credentials.clearCalls)
    }

    @Test
    fun `offline logout still signs out on this device`() = runBlocking {
        goTrue.routes[GoTrueRoute.LOGOUT] = failWith(IOException("offline"))
        val stack = signedInStack()

        stack.repository.signOut()

        stack.awaitState(AuthSessionState.SignedOut)
        assertNull(store.stored)
        assertEquals(1, stack.credentials.clearCalls)
    }

    @Test
    fun `logout server error still signs out on this device`() = runBlocking {
        goTrue.routes[GoTrueRoute.LOGOUT] = jsonResponse(HttpStatusCode.InternalServerError, GoTrueBody.SERVER_ERROR)
        val stack = signedInStack()

        stack.repository.signOut()

        stack.awaitState(AuthSessionState.SignedOut)
        assertNull(store.stored)
    }

    private suspend fun signedOutStack() = AuthStack(store, goTrue).also {
        stacks += it
        it.awaitState(AuthSessionState.SignedOut)
    }

    private suspend fun signedInStack(): AuthStack {
        store.stored = sampleSession()
        return AuthStack(store, goTrue).also {
            stacks += it
            it.awaitState(AuthSessionState.SignedIn(SUNNER_EMAIL))
        }
    }
}
