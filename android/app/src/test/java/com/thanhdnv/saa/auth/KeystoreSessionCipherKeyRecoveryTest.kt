package com.thanhdnv.saa.auth

import android.security.keystore.KeyPermanentlyInvalidatedException
import java.security.KeyStoreException
import java.security.ProviderException
import java.security.SecureRandom
import java.security.UnrecoverableKeyException
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * When [KeystoreSessionCipher] replaces the session key. AndroidKeyStore is absent on the JVM and an emulator cannot
 * put a key in this state (removing the lock screen deletes auth-bound keys rather than invalidating them), so an
 * in-memory key store stands in, with plain AES keys that the JVM's own GCM implementation uses.
 */
class KeystoreSessionCipherKeyRecoveryTest {
    private val keys = InMemorySessionKeyStore()
    private val cipher = KeystoreSessionCipher(keys)

    @Test
    fun `unrecoverable key entry - the save replaces the key and its blob decrypts`() {
        keys.loadFailure = UnrecoverableKeyException("Failed to obtain information about key")

        val blob = cipher.encrypt(PLAINTEXT)

        assertEquals(1, keys.deleteCalls)
        assertArrayEquals(PLAINTEXT, cipher.decrypt(blob))
    }

    @Test
    fun `key permanently invalidated - the save replaces it and its blob decrypts`() {
        keys.key = PermanentlyInvalidatedKey

        val blob = cipher.encrypt(PLAINTEXT)

        assertEquals(1, keys.deleteCalls)
        assertArrayEquals(PLAINTEXT, cipher.decrypt(blob))
    }

    @Test
    fun `Keystore failing for now - the save fails as is and the key is never replaced`() {
        listOf(ProviderException("Keystore operation failed"), KeyStoreException("System busy")).forEach { failure ->
            keys.loadFailure = failure

            val error = runCatching { cipher.encrypt(PLAINTEXT) }.exceptionOrNull()

            assertSame(failure, error)
        }
        assertEquals(0, keys.deleteCalls)
        assertEquals(0, keys.createCalls)
    }

    @Test
    fun `decrypting never replaces the key - an unrecoverable entry is reported to the caller`() {
        val blob = cipher.encrypt(PLAINTEXT)
        keys.loadFailure = UnrecoverableKeyException("Failed to obtain information about key")

        val error = runCatching { cipher.decrypt(blob) }.exceptionOrNull()

        assertTrue("got $error", error is UnrecoverableKeyException) // the manager discards the blob (N1)
        assertEquals(0, keys.deleteCalls)
        assertEquals(1, keys.createCalls)
    }

    private class InMemorySessionKeyStore : SessionKeyStore {
        var key: SecretKey? = null
        var loadFailure: Exception? = null
        var createCalls = 0
        var deleteCalls = 0

        override fun load(): SecretKey? {
            loadFailure?.let { throw it }
            return key
        }

        override fun create(): SecretKey {
            createCalls++
            return SecretKeySpec(ByteArray(32).also { SecureRandom().nextBytes(it) }, "AES").also { key = it }
        }

        override fun delete() {
            deleteCalls++
            key = null
            loadFailure = null
        }
    }

    /** A key the cipher provider refuses for good at init, as AndroidKeyStore does once a key is invalidated. */
    private object PermanentlyInvalidatedKey : SecretKey {
        override fun getAlgorithm() = "AES"

        override fun getFormat() = "RAW"

        override fun getEncoded(): ByteArray = throw KeyPermanentlyInvalidatedException()
    }

    private companion object {
        val PLAINTEXT = "session".encodeToByteArray()
    }
}
