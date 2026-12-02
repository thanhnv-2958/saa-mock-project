package com.thanhdnv.saa.auth

import android.security.keystore.KeyPermanentlyInvalidatedException
import android.util.Log
import java.security.GeneralSecurityException
import java.security.UnrecoverableKeyException
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-256-GCM with the key in [keyStore] (production: non-exportable, AndroidKeyStore). Output = 12-byte random
 * IV || ciphertext+tag. Encrypting creates the key on first use (or after it was lost); decrypting never creates one.
 */
class KeystoreSessionCipher(private val keyStore: SessionKeyStore = AndroidSessionKeyStore()) : SessionCipher {

    override fun encrypt(plaintext: ByteArray): ByteArray {
        val cipher = synchronized(keyLock) { cipherForEncryption() } // Keystore picks a random IV
        return cipher.iv + cipher.doFinal(plaintext)
    }

    override fun decrypt(ciphertext: ByteArray): ByteArray {
        if (ciphertext.size <= IV_SIZE_BYTES) throw UndecryptableSessionException("Ciphertext too short")
        val key = keyStore.load() ?: throw UndecryptableSessionException("Session key is missing")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_SIZE_BITS, ciphertext, 0, IV_SIZE_BYTES))
        return cipher.doFinal(ciphertext, IV_SIZE_BYTES, ciphertext.size - IV_SIZE_BYTES)
    }

    /**
     * A cipher ready to encrypt with the session key, creating the key on first use. Called under [keyLock] (one
     * lock for all instances, since they share the alias): look-up, creation and init are one step, so two saves can
     * never each create or replace a key and leave a blob that no key opens.
     *
     * A key the Keystore will never use again (unrecoverable entry, permanently invalidated) is replaced: whatever it
     * sealed is unreadable already, and this save writes a new blob. Without that, every later save, so every
     * sign-in, would fail until the app's data is cleared. A failure of the moment (ProviderException,
     * KeyStoreException) propagates instead: never replace a key that may still open the stored session.
     */
    private fun cipherForEncryption(): Cipher = try {
        encryptingCipher(keyStore.load() ?: keyStore.create())
    } catch (e: GeneralSecurityException) {
        if (e !is UnrecoverableKeyException && e !is KeyPermanentlyInvalidatedException) throw e
        Log.w(TAG, "Session key is unusable (${e.javaClass.simpleName}); replacing it")
        keyStore.delete()
        encryptingCipher(keyStore.create()) // a fresh Cipher: one whose init failed may not be usable again
    }

    private fun encryptingCipher(key: SecretKey): Cipher =
        Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key) }

    private companion object {
        const val TAG = "KeystoreSessionCipher"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_SIZE_BYTES = 12
        const val TAG_SIZE_BITS = 128
        val keyLock = Any()
    }
}
