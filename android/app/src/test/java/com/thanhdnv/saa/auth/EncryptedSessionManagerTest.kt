package com.thanhdnv.saa.auth

import android.security.keystore.KeyPermanentlyInvalidatedException
import io.github.jan.supabase.auth.exception.NoSessionFoundException
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStoreException
import java.security.ProviderException
import java.security.UnrecoverableKeyException
import java.util.Base64
import javax.crypto.AEADBadTagException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EncryptedSessionManagerTest {
    private val blobStore = InMemoryBlobStore()
    private val cipher = XorTestCipher()
    private val manager = EncryptedSessionManager(cipher, blobStore)

    @Test
    fun `round trip returns the original session`() = runTest {
        val session = sampleSession()

        manager.saveSession(session)

        assertEquals(session, manager.loadSession())
    }

    @Test
    fun `stored blob is ciphertext, not the session JSON`() = runTest {
        manager.saveSession(sampleSession())

        val blob = requireNotNull(blobStore.blob)
        listOf("access-token-123", "refresh-token-456", SUNNER_EMAIL, "refresh_token", "{").forEach { secret ->
            assertFalse("blob leaks '$secret'", blob.contains(secret))
            assertFalse("decoded blob leaks '$secret'", String(Base64.getDecoder().decode(blob)).contains(secret))
        }
    }

    @Test
    fun `blob lost for good (key gone or unusable, bad GCM tag) is no session and is removed`() = runTest {
        listOf(
            UndecryptableSessionException("Session key is missing"),
            KeyPermanentlyInvalidatedException(),
            // AndroidKeyStore's usual permanent state after an OS or secure-hardware reset.
            UnrecoverableKeyException("Failed to obtain information about key"),
            AEADBadTagException("Tag mismatch"), // tampered, or another key under the same alias
        ).forEach { failure ->
            manager.saveSession(sampleSession())
            cipher.decryptFailure = failure

            assertNoSession()
            assertNull(failure.javaClass.simpleName, blobStore.blob)
        }
    }

    @Test
    fun `Keystore failing for now is rethrown and the blob is kept`() = runTest {
        manager.saveSession(sampleSession())
        listOf(
            ProviderException("Keystore operation failed"),
            KeyStoreException("System busy"),
            GeneralSecurityException("Unknown Keystore error"),
        ).forEach { failure ->
            cipher.decryptFailure = failure

            val error = runCatching { manager.loadSession() }.exceptionOrNull()

            // Same type and message; coroutine stack-trace recovery may hand back a copy, not the instance.
            assertEquals(failure.javaClass, error?.javaClass)
            assertEquals(failure.message, error?.message)
            assertNotNull(failure.javaClass.simpleName, blobStore.blob)
        }
        cipher.decryptFailure = null
        assertEquals(SUNNER_EMAIL, manager.loadSession().user?.email)
    }

    @Test
    fun `garbage Base64 is no session and is removed`() = runTest {
        blobStore.blob = "%%% not base64 %%%"

        assertNoSession()
        assertNull(blobStore.blob)
    }

    @Test
    fun `truncated blob is no session and is removed`() = runTest {
        manager.saveSession(sampleSession())
        blobStore.blob = blobStore.blob!!.take(12)

        assertNoSession()
        assertNull(blobStore.blob)
    }

    @Test
    fun `only a failed disk write is relabelled - a Keystore failure while saving keeps its own type`() = runTest {
        cipher.encryptFailure = ProviderException("Keystore operation failed")
        val keystoreError = runCatching { manager.saveSession(sampleSession()) }.exceptionOrNull()
        assertEquals(ProviderException::class.java, keystoreError?.javaClass)

        cipher.encryptFailure = null
        blobStore.writeFailure = IOException("Could not persist the session")
        val writeError = runCatching { manager.saveSession(sampleSession()) }.exceptionOrNull()
        assertTrue("got $writeError", writeError is SessionPersistenceException) // not an IOException: not "offline"
    }

    @Test
    fun `empty store is no session`() = runTest {
        assertNoSession()
    }

    @Test
    fun `deleteSession removes the blob`() = runTest {
        manager.saveSession(sampleSession())

        manager.deleteSession()

        assertNull(blobStore.blob)
    }

    private suspend fun assertNoSession() {
        val error = runCatching { manager.loadSession() }.exceptionOrNull()
        assertTrue("expected NoSessionFoundException, got $error", error is NoSessionFoundException)
    }
}
