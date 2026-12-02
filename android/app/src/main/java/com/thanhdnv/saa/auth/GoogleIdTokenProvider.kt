package com.thanhdnv.saa.auth

import android.content.Context

/** Gets a Google ID token from the on-device account picker (INT-001). */
interface GoogleIdTokenProvider {
    /**
     * Opens the account picker and returns the chosen account's ID token.
     *
     * @param activityContext an Activity context; the picker is shown on top of it. It is used only for this call.
     * @param hashedNonce SHA-256 hex of the raw nonce later sent to Supabase.
     * @throws Exception anything from the picker, including cancellation; [SignInFailureClassifier] maps it.
     */
    suspend fun getIdToken(activityContext: Context, hashedNonce: String): String

    /** Forgets the last chosen account so the picker shows again after logout. Best effort: never throws. */
    suspend fun clearCredentialState()
}
