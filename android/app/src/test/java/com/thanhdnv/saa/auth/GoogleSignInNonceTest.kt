package com.thanhdnv.saa.auth

import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleSignInNonceTest {

    @Test
    fun `hashed is the lowercase SHA-256 hex of raw`() {
        val nonce = GoogleSignInNonce.create()

        val expected = MessageDigest.getInstance("SHA-256")
            .digest(nonce.raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        assertEquals(expected, nonce.hashed)
        assertTrue(nonce.hashed.matches(Regex("^[0-9a-f]{64}$")))
    }

    @Test
    fun `each nonce is new`() {
        val first = GoogleSignInNonce.create()
        val second = GoogleSignInNonce.create()

        assertNotEquals(first.raw, second.raw)
        assertTrue(first.raw.length >= 32)
    }
}
