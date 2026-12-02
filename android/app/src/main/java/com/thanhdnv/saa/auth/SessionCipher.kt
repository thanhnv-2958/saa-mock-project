package com.thanhdnv.saa.auth

import android.security.keystore.KeyPermanentlyInvalidatedException
import java.security.GeneralSecurityException
import java.security.UnrecoverableKeyException
import javax.crypto.AEADBadTagException

/** Encrypts the serialized session before it reaches disk. */
interface SessionCipher {
    /** @throws GeneralSecurityException when the key cannot be created or used. */
    fun encrypt(plaintext: ByteArray): ByteArray

    /**
     * Definitive failures, the data can never be decrypted: [UndecryptableSessionException] (key missing, data not
     * produced by this cipher), [KeyPermanentlyInvalidatedException], [UnrecoverableKeyException],
     * [AEADBadTagException]. Anything else thrown (e.g. ProviderException, KeyStoreException) is a Keystore failure of
     * the moment and may succeed later.
     */
    fun decrypt(ciphertext: ByteArray): ByteArray
}
