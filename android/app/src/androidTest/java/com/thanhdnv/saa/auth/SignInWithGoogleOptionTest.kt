package com.thanhdnv.saa.auth

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** The account picker request (needs a real Bundle): Supabase's audience and nonce, and every Google account allowed. */
@RunWith(AndroidJUnit4::class)
class SignInWithGoogleOptionTest {

    @Test
    fun optionCarriesClientIdAndNonceAndNoHostedDomainFilter() {
        val option = CredentialManagerGoogleIdTokenProvider.signInOption("web-client-id", "hashed-nonce")

        assertEquals("web-client-id", option.serverClientId)
        assertEquals("hashed-nonce", option.nonce)
        assertNull("any Google account may sign in", option.hostedDomainFilter)
    }
}
