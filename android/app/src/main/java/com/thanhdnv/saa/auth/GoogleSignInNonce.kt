package com.thanhdnv.saa.auth

import java.security.MessageDigest
import java.util.UUID

/**
 * One-time nonce for a Google sign-in. Google receives [hashed] and puts it in the ID token; Supabase receives
 * [raw], hashes it and compares, so a stolen ID token cannot be replayed into another sign-in.
 */
class GoogleSignInNonce private constructor(val raw: String, val hashed: String) {
    companion object {
        fun create(): GoogleSignInNonce {
            val raw = UUID.randomUUID().toString() // SecureRandom-backed
            return GoogleSignInNonce(raw, sha256Hex(raw))
        }

        private fun sha256Hex(value: String): String =
            MessageDigest.getInstance("SHA-256")
                .digest(value.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
    }
}
