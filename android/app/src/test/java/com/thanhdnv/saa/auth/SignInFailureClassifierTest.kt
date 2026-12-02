package com.thanhdnv.saa.auth

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import io.ktor.client.plugins.HttpRequestTimeoutException
import java.io.IOException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Test

/** RestException (HTTP) paths need a real response object; they are covered in SupabaseAuthRepositoryTest. */
class SignInFailureClassifierTest {

    @Test
    fun `picker cancellation is not an error`() {
        assertEquals(SignInFailure.Cancelled, SignInFailureClassifier.classify(GetCredentialCancellationException()))
    }

    @Test
    fun `picker and credential parsing failures are generic`() {
        listOf(
            NoCredentialException(),
            GetCredentialUnknownException(),
            GoogleIdTokenParsingException(IllegalArgumentException("bad credential bundle")),
            IllegalStateException("unexpected credential type"),
        ).forEach { error ->
            assertEquals(error.javaClass.simpleName, failed(SignInErrorType.Generic), SignInFailureClassifier.classify(error))
        }
    }

    @Test
    fun `IO failures and timeouts are network errors`() {
        listOf(
            IOException("connection reset"),
            UnknownHostException("10.0.2.2"),
            HttpRequestTimeoutException("http://10.0.2.2:54321/auth/v1/token", 10_000),
        ).forEach { error ->
            assertEquals(error.javaClass.simpleName, failed(SignInErrorType.Network), SignInFailureClassifier.classify(error))
        }
    }

    @Test
    fun `unknown runtime errors are generic`() {
        assertEquals(SignInErrorType.Generic, SignInFailureClassifier.errorType(RuntimeException("boom")))
    }

    private fun failed(type: SignInErrorType) = SignInFailure.Failed(type)
}
