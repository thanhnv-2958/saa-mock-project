package com.thanhdnv.saa.auth

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.jan.supabase.auth.exception.NoSessionFoundException
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import java.io.File
import java.security.KeyStore
import java.util.Base64
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The production storage stack on a real device: AndroidKeyStore + SharedPreferences (absent on the JVM). */
@RunWith(AndroidJUnit4::class)
class KeystoreEncryptedSessionStorageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val blobStore = SharedPreferencesSessionBlobStore(context)
    private val prefsFile = File(context.dataDir, "shared_prefs/saa_secure_session.xml")
    private val session = UserSession(
        accessToken = "access-token-device-123",
        refreshToken = "refresh-token-device-456",
        expiresIn = 3600,
        tokenType = "bearer",
        user = UserInfo(aud = "authenticated", id = "user-1", email = EMAIL),
    )

    @Before
    @After
    fun clean() {
        blobStore.remove()
        deleteKey()
    }

    @Test
    fun roundTrip_freshInstancesLoadTheSavedSession() = runBlocking {
        newStack().saveSession(session)

        assertEquals(session, newStack().loadSession())
    }

    @Test
    fun noPlaintextTokenOrEmailOnDisk() = runBlocking {
        newStack().saveSession(session)

        val raw = prefsFile.readText()
        assertTrue("session blob missing", raw.contains("name=\"session\""))
        // Also check under the Base64 layer: encoding alone would hide the strings from a plain text search.
        val decoded = String(Base64.getDecoder().decode(requireNotNull(blobStore.read())), Charsets.ISO_8859_1)
        listOf("access-token-device-123", "refresh-token-device-456", EMAIL, "refresh_token", "access_token")
            .forEach { secret ->
                assertFalse("file leaks '$secret'", raw.contains(secret))
                assertFalse("decoded blob leaks '$secret'", decoded.contains(secret))
            }
    }

    @Test
    fun missingKey_isNoSession_blobRemoved_andNextSaveRecreatesTheKey() = runBlocking {
        newStack().saveSession(session)
        deleteKey()
        val manager = newStack()

        assertNoSession(manager)
        assertNull(blobStore.read())

        manager.saveSession(session)
        assertEquals(session, newStack().loadSession())
    }

    @Test
    fun replacedKeyUnderTheSameAlias_isNoSession() = runBlocking {
        newStack().saveSession(session)
        deleteKey()
        KeystoreSessionCipher().encrypt(byteArrayOf(1)) // a new, different key under the same alias

        assertNoSession(newStack())
        assertNull(blobStore.read())
    }

    @Test
    fun concurrentFirstEncryptions_shareOneKey_soEveryResultDecrypts() {
        repeat(ROUNDS) {
            deleteKey()
            val start = CountDownLatch(1)
            val pool = Executors.newFixedThreadPool(THREADS)
            val pending = (1..THREADS).map { i ->
                pool.submit<ByteArray> {
                    start.await()
                    KeystoreSessionCipher().encrypt(byteArrayOf(i.toByte()))
                }
            }
            start.countDown()
            val ciphertexts = pending.map { it.get(30, TimeUnit.SECONDS) }
            pool.shutdown()

            ciphertexts.forEachIndexed { index, ciphertext ->
                assertArrayEquals(byteArrayOf((index + 1).toByte()), KeystoreSessionCipher().decrypt(ciphertext))
            }
        }
    }

    @Test
    fun deferredDeleteOverEncryption_blockedDeleteKeepsBlob_allowedDeleteRemovesIt() = runBlocking {
        val manager = newStack()
        manager.saveSession(session)

        manager.deleteSession() // SDK-initiated (server rejected): blocked
        assertTrue(manager.deletionBlocked.value)
        assertNotNull(blobStore.read())
        assertEquals(session, newStack().loadSession()) // app killed and relaunched: still there

        manager.allowDeletion { manager.deleteSession() } // OK tapped / logout
        assertNull(blobStore.read())
        assertNoSession(newStack())
    }

    private fun newStack() = DeferredDeleteSessionManager(
        EncryptedSessionManager(KeystoreSessionCipher(), SharedPreferencesSessionBlobStore(context)),
    )

    private suspend fun assertNoSession(manager: DeferredDeleteSessionManager) {
        val error = runCatching { manager.loadSession() }.exceptionOrNull()
        assertTrue("expected NoSessionFoundException, got $error", error is NoSessionFoundException)
    }

    private fun deleteKey() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry("saa_session_key")

    private companion object {
        const val EMAIL = "sunner@sun-asterisk.com"
        const val ROUNDS = 3
        const val THREADS = 8
    }
}
