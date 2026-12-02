package com.thanhdnv.saa.auth

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException

/** Thrown when GOOGLE_WEB_CLIENT_ID is missing from local.properties; shown to the user as a generic error. */
class GoogleSignInNotConfiguredException : IllegalStateException("GOOGLE_WEB_CLIENT_ID is blank")

/**
 * "Sign in with Google" button flow via Credential Manager. Lists every Google account on the device (not limited
 * by the auto sign-in prompt setting) and accepts any of them: there is no hosted-domain filter.
 *
 * @param webClientId the Web OAuth client ID; it is the audience Supabase checks in the ID token.
 */
class CredentialManagerGoogleIdTokenProvider(
    private val appContext: Context,
    private val webClientId: String,
) : GoogleIdTokenProvider {

    override suspend fun getIdToken(activityContext: Context, hashedNonce: String): String {
        if (webClientId.isBlank()) {
            Log.e(TAG, "GOOGLE_WEB_CLIENT_ID is blank. Set it in android/local.properties.")
            throw GoogleSignInNotConfiguredException()
        }
        val request = GetCredentialRequest.Builder().addCredentialOption(signInOption(webClientId, hashedNonce)).build()
        val response = CredentialManager.create(activityContext).getCredential(activityContext, request)
        return idTokenOf(response.credential)
    }

    override suspend fun clearCredentialState() {
        try {
            CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Could not clear credential state (${e.javaClass.simpleName}); ignored")
        }
    }

    companion object {
        private const val TAG = "GoogleIdTokenProvider"

        private val GOOGLE_ID_TOKEN_TYPES = setOf(
            GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL,
            GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_SIWG_CREDENTIAL,
        )

        /** The picker request: token audience and nonce only, so every Google account on the device is offered. */
        internal fun signInOption(webClientId: String, hashedNonce: String): GetSignInWithGoogleOption =
            GetSignInWithGoogleOption.Builder(webClientId).setNonce(hashedNonce).build()

        /** @throws IllegalStateException for any other credential; GoogleIdTokenParsingException for a bad bundle. */
        internal fun idTokenOf(credential: Credential): String {
            check(credential is CustomCredential && credential.type in GOOGLE_ID_TOKEN_TYPES) {
                "Unexpected credential type ${credential.type}"
            }
            return GoogleIdTokenCredential.createFrom(credential.data).idToken
        }
    }
}
