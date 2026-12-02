package com.thanhdnv.saa.auth

import android.security.keystore.KeyPermanentlyInvalidatedException
import android.util.Log
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.exception.NoSessionFoundException
import io.github.jan.supabase.auth.user.UserSession
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.UnrecoverableKeyException
import java.util.Base64
import javax.crypto.AEADBadTagException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Stores the session as Base64(ciphertext) so no token or email is readable on disk.
 *
 * A blob lost for good (key missing, permanently invalidated or unrecoverable, bad GCM tag from tampering or a
 * replaced key, malformed bytes) means "no session": it is removed and the user signs in again. Not a server rejection,
 * so no session-expired dialog follows. Any other Keystore failure is one of the moment (busy or locked secure
 * hardware): it is rethrown and the blob is kept, so the session survives it.
 */
class EncryptedSessionManager(
    private val cipher: SessionCipher,
    private val blobStore: SessionBlobStore,
) : SessionManager {

    override suspend fun saveSession(session: UserSession) = withContext(Dispatchers.IO) {
        val plaintext = sessionJson.encodeToString(UserSession.serializer(), session).encodeToByteArray()
        val blob = Base64.getEncoder().encodeToString(cipher.encrypt(plaintext)) // Keystore errors pass through as is
        try {
            blobStore.write(blob)
        } catch (e: IOException) {
            // Only the disk write is relabelled: as an IOException, sign-in would report it as being offline.
            throw SessionPersistenceException(e)
        }
    }

    override suspend fun loadSession(): UserSession = withContext(Dispatchers.IO) {
        val blob = blobStore.read() ?: throw NoSessionFoundException()
        val ciphertext = try {
            Base64.getDecoder().decode(blob)
        } catch (e: IllegalArgumentException) {
            discard(e)
        }
        val plaintext = try {
            cipher.decrypt(ciphertext)
        } catch (e: GeneralSecurityException) {
            if (e.isDefinitiveLoss()) discard(e) else throw e
        }
        try {
            sessionJson.decodeFromString(UserSession.serializer(), plaintext.decodeToString())
        } catch (e: IllegalArgumentException) { // includes SerializationException: decrypted bytes are not a session
            discard(e)
        }
    }

    override suspend fun deleteSession() = withContext(Dispatchers.IO) {
        blobStore.remove()
    }

    private fun discard(e: Exception): Nothing {
        // Class name only: serialization messages can quote the decrypted JSON, which holds tokens.
        Log.w(TAG, "Stored session is unreadable (${e.javaClass.simpleName}); discarding it")
        blobStore.remove()
        throw NoSessionFoundException()
    }

    private fun GeneralSecurityException.isDefinitiveLoss() =
        this is UndecryptableSessionException || // key missing, ciphertext too short
            this is KeyPermanentlyInvalidatedException || // key invalidated, e.g. secure lock screen removed
            this is UnrecoverableKeyException || // key entry unusable, the usual state after an OS/secure-HW reset
            this is AEADBadTagException // tampered data, or a different key under the same alias

    private companion object {
        const val TAG = "EncryptedSession"

        // encodeDefaults keeps expiresAt, which otherwise could be dropped as a computed default.
        val sessionJson = Json {
            encodeDefaults = true
            ignoreUnknownKeys = true
        }
    }
}
