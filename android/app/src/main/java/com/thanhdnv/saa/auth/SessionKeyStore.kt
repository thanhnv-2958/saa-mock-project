package com.thanhdnv.saa.auth

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.UnrecoverableKeyException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** Where the session's AES key lives. Kept apart from [KeystoreSessionCipher], which decides when to replace it. */
interface SessionKeyStore {
    /**
     * The key, or null when there is none.
     * @throws UnrecoverableKeyException when an entry exists but can never be used again.
     */
    fun load(): SecretKey?

    /** Creates a new key, replacing any entry under the same name. */
    fun create(): SecretKey

    fun delete()
}

/** A non-exportable AES-256 key for GCM in AndroidKeyStore, under [alias]. */
class AndroidSessionKeyStore(private val alias: String = KEY_ALIAS) : SessionKeyStore {

    override fun load(): SecretKey? = keyStore().getKey(alias, null) as? SecretKey

    override fun create(): SecretKey {
        val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_SIZE_BITS)
            .setRandomizedEncryptionRequired(true)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
            .apply { init(spec) }
            .generateKey()
    }

    override fun delete() = keyStore().deleteEntry(alias)

    private fun keyStore() = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }

    companion object {
        const val KEY_ALIAS = "saa_session_key"
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val KEY_SIZE_BITS = 256
    }
}
