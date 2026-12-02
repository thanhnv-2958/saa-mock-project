package com.thanhdnv.saa.auth

import io.ktor.http.HttpStatusCode
import java.io.IOException
import java.security.ProviderException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** The encrypted storage failing underneath the repository: what the user sees, and what happens to the session. */
class SupabaseAuthRepositoryStorageFailureTest {
    private val blobs = InMemoryBlobStore()
    private val cipher = XorTestCipher()
    private val goTrue = FakeGoTrue()
    private val stacks = mutableListOf<AuthStack>()

    @After
    fun tearDown() = runBlocking { stacks.forEach { it.close() } }

    @Test
    fun `Keystore failing at launch - splash stays, never Login, session kept - then Home once it answers`() =
        runBlocking {
            EncryptedSessionManager(cipher, blobs).saveSession(sampleSession())
            cipher.decryptFailure = ProviderException("Keystore operation failed")

            val stack = newStack()

            // Signed in or not is unknown: neither Login (it would look like a logout) nor Home (no session to use).
            stack.assertStays(AuthSessionState.Loading, window = 1.seconds)
            assertNotNull(blobs.blob)

            cipher.decryptFailure = null
            stack.awaitState(AuthSessionState.SignedIn(SUNNER_EMAIL))
        }

    @Test
    fun `Keystore that never answers - splash while retrying, then Login, session kept for the next launch`() =
        runBlocking {
            EncryptedSessionManager(cipher, blobs).saveSession(sampleSession())
            cipher.decryptFailure = ProviderException("Keystore operation failed")

            val stack = newStack()

            stack.assertStays(AuthSessionState.Loading, window = 5.seconds)
            stack.awaitState(AuthSessionState.SignedOut, timeout = 10.seconds) // bounded: Login, not a splash for ever
            assertEquals(6, cipher.decryptCalls)
            assertNotNull(blobs.blob) // an outage is not a logout

            cipher.decryptFailure = null
            newStack().awaitState(AuthSessionState.SignedIn(SUNNER_EMAIL)) // next launch: the session is back
        }

    @Test
    fun `session that cannot be saved after a successful exchange is a generic error, not a network one`() =
        runBlocking {
            goTrue.routes[GoTrueRoute.ID_TOKEN] = jsonResponse(HttpStatusCode.OK, GoTrueBody.SESSION)
            blobs.writeFailure = IOException("Could not persist the session") // what the prefs store throws
            val stack = newStack().also { it.awaitState(AuthSessionState.SignedOut) }

            val result = stack.repository.signInWithGoogle("google-id-token", "raw-nonce")

            assertEquals(SignInResult.Failure(SignInErrorType.Generic), result)
            stack.assertStays(AuthSessionState.SignedOut) // the SDK saves before it signs in: nothing half done
            assertNull(blobs.blob)
        }

    /**
     * Guard on the SDK, which calls saveSession from its background refresh job too: a failed save there is caught by
     * that job (treated like a network failure, retried after the SDK's 10 s retry delay), so the user stays signed in
     * and the refresh recovers once the disk does. Green before and after the N2 change by design; it fails if an SDK
     * upgrade stops surviving such a save.
     */
    @Test
    fun `a save failing inside the SDK background refresh keeps the user signed in, then the retry recovers`() =
        runBlocking {
            // Past 80% of its lifetime: the SDK refreshes it right after loading it.
            val nearExpiry = sampleSession(expiresAt = Clock.System.now() + 5.minutes)
            EncryptedSessionManager(cipher, blobs).saveSession(nearExpiry)
            goTrue.routes[GoTrueRoute.REFRESH] = jsonResponse(HttpStatusCode.OK, GoTrueBody.SESSION)
            blobs.writeFailure = IOException("Could not persist the session")
            val stack = newStack()

            goTrue.awaitCalls(GoTrueRoute.REFRESH)
            stack.assertStays(AuthSessionState.SignedIn(SUNNER_EMAIL), window = 1.seconds)
            blobs.writeFailure = null

            goTrue.awaitCalls(GoTrueRoute.REFRESH, count = 2, timeout = 15.seconds) // the job is alive and retries
            stack.awaitState(AuthSessionState.SignedIn(SUNNER_EMAIL))
            withTimeout(5.seconds) { while (storedAccessToken() != "server-access-token") delay(10) }
        }

    private suspend fun storedAccessToken() = blobs.blob?.let { EncryptedSessionManager(cipher, blobs).loadSession() }
        ?.accessToken

    private fun newStack() = AuthStack(EncryptedSessionManager(cipher, blobs), goTrue).also { stacks += it }
}
