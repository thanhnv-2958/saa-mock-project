package com.thanhdnv.saa.auth

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import java.io.IOException

internal sealed interface SignInFailure {
    /** The user closed the account picker: not an error, the screen returns to idle. */
    data object Cancelled : SignInFailure

    data class Failed(val type: SignInErrorType) : SignInFailure
}

/** Maps anything thrown during sign-in (account picker or Supabase exchange) to what the user should see. */
internal object SignInFailureClassifier {
    fun classify(error: Throwable): SignInFailure =
        if (error is GetCredentialCancellationException) SignInFailure.Cancelled else SignInFailure.Failed(errorType(error))

    fun errorType(error: Throwable): SignInErrorType = when (error) {
        // supabase-kt wraps every transport failure in HttpRequestException; timeouts stay HttpRequestTimeoutException.
        // Both are IOExceptions.
        is IOException -> SignInErrorType.Network
        is NoCredentialException -> SignInErrorType.Generic // INT-001: no usable Google account on the device
        // Any Google account may sign in, so an HTTP refusal (RestException, 403 included) has no message of its own.
        else -> SignInErrorType.Generic
    }
}
