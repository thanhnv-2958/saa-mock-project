package com.thanhdnv.saa.auth

import java.io.IOException
import java.security.GeneralSecurityException

/**
 * The stored ciphertext can never be decrypted: its key is gone, or the bytes are not something the cipher produced.
 * A definitive loss, unlike a Keystore failure of the moment (busy or locked secure hardware), which is retried.
 */
class UndecryptableSessionException(message: String) : GeneralSecurityException(message)

/**
 * The session could not be written to the device. Deliberately not an IOException: a full disk after a successful
 * exchange is not a connection problem, so sign-in reports it as a generic failure.
 */
class SessionPersistenceException(cause: IOException) : Exception("Could not persist the session", cause)
