package com.thanhdnv.saa.auth

import androidx.credentials.CustomCredential
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

/** Credential Manager returns Google ID tokens under two credential types; both must work (needs a real Bundle). */
@RunWith(AndroidJUnit4::class)
class GoogleIdTokenCredentialParsingTest {
    private val idToken = unsignedJwt("""{"iss":"https://accounts.google.com","sub":"1234","email":"sunner@sun-asterisk.com"}""")

    private val googleIdTokenData =
        GoogleIdTokenCredential.Builder().setId("sunner@sun-asterisk.com").setIdToken(idToken).build().data

    @Test
    fun bothGoogleCredentialTypesYieldTheIdToken() {
        listOf(
            GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL,
            GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_SIWG_CREDENTIAL,
        ).forEach { type ->
            assertEquals(type, idToken, CredentialManagerGoogleIdTokenProvider.idTokenOf(CustomCredential(type, googleIdTokenData)))
        }
    }

    /** A valid Google ID-token bundle under a foreign type: only the type check can refuse it (not a parse error). */
    @Test
    fun otherCredentialTypesAreRejected() {
        assertThrows(IllegalStateException::class.java) {
            CredentialManagerGoogleIdTokenProvider.idTokenOf(CustomCredential("com.example.OTHER_CREDENTIAL", googleIdTokenData))
        }
    }

    private fun unsignedJwt(payload: String): String {
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val header = encoder.encodeToString("""{"alg":"none","typ":"JWT"}""".toByteArray())
        return "$header.${encoder.encodeToString(payload.toByteArray())}.signature"
    }
}
