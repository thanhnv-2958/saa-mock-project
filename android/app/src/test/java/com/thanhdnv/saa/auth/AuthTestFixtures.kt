package com.thanhdnv.saa.auth

import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.exception.NoSessionFoundException
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

internal const val SUNNER_EMAIL = "sunner@sun-asterisk.com"

internal fun sampleSession(
    email: String = SUNNER_EMAIL,
    accessToken: String = "access-token-123",
    refreshToken: String = "refresh-token-456",
    expiresIn: Duration = 1.hours,
    expiresAt: Instant = Clock.System.now() + expiresIn,
) = UserSession(
    accessToken = accessToken,
    refreshToken = refreshToken,
    expiresIn = expiresIn.inWholeSeconds,
    tokenType = "bearer",
    user = UserInfo(aud = "authenticated", id = "user-1", email = email),
    expiresAt = expiresAt,
)

/** Plays the role of disk storage: create new managers over the same instance to simulate a process restart. */
internal class InMemorySessionStore(var stored: UserSession? = null) : SessionManager {
    var deleteCalls = 0
        private set

    override suspend fun saveSession(session: UserSession) {
        stored = session
    }

    override suspend fun loadSession(): UserSession = stored ?: throw NoSessionFoundException()

    override suspend fun deleteSession() {
        deleteCalls++
        stored = null
    }
}

/** In-memory stand-in for the SharedPreferences blob store. [writeFailure] makes the next writes fail. */
internal class InMemoryBlobStore : SessionBlobStore {
    var blob: String? = null
    var writeFailure: Exception? = null

    override fun read(): String? = blob

    override fun write(blob: String) {
        writeFailure?.let { throw it }
        this.blob = blob
    }

    override fun remove() {
        blob = null
    }
}

/** Reversible stand-in for the Keystore cipher (AndroidKeyStore does not exist on the JVM). */
internal class XorTestCipher : SessionCipher {
    /** Thrown by every encrypt / decrypt while set, as the Keystore would. */
    @Volatile var encryptFailure: Exception? = null
    @Volatile var decryptFailure: Exception? = null
    private val decrypts = AtomicInteger()
    val decryptCalls: Int get() = decrypts.get()

    override fun encrypt(plaintext: ByteArray): ByteArray {
        encryptFailure?.let { throw it }
        return plaintext.xor()
    }

    override fun decrypt(ciphertext: ByteArray): ByteArray {
        decrypts.incrementAndGet()
        decryptFailure?.let { throw it }
        return ciphertext.xor()
    }

    private fun ByteArray.xor() = ByteArray(size) { (this[it].toInt() xor 0x5A).toByte() }
}
