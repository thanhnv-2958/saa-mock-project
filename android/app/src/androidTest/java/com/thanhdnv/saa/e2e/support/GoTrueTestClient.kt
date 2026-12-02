package com.thanhdnv.saa.e2e.support

import android.content.Context
import com.thanhdnv.saa.BuildConfig
import com.thanhdnv.saa.auth.EncryptedSessionManager
import com.thanhdnv.saa.auth.KeystoreSessionCipher
import com.thanhdnv.saa.auth.SharedPreferencesSessionBlobStore
import io.github.jan.supabase.auth.exception.NoSessionFoundException
import io.github.jan.supabase.auth.user.UserSession
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.time.Clock
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

/** What GoTrue answered: the HTTP status and its `error_code`. Never the body, never the token. */
data class GoTrueAnswer(val status: Int, val errorCode: String?) {
    override fun toString() = "HTTP $status" + (errorCode?.let { " $it" } ?: "")
}

/**
 * Talks to the local GoTrue the app uses, as the signed-in user, with the app's own publishable key: no service-role
 * key and no other secret. The session is read through the production storage classes, exactly as the app reads it.
 */
class GoTrueTestClient(private val context: Context) {
    private val authUrl = BuildConfig.SUPABASE_URL.trimEnd('/') + "/auth/v1"

    /** The session on disk, decrypted with the app's Keystore key; null when none is stored. */
    fun storedSession(): UserSession? = runBlocking {
        try {
            EncryptedSessionManager(KeystoreSessionCipher(), SharedPreferencesSessionBlobStore(context)).loadSession()
        } catch (e: NoSessionFoundException) {
            null
        }
    }

    fun hasStoredSession(): Boolean = SharedPreferencesSessionBlobStore(context).read() != null

    fun getUser(accessToken: String): GoTrueAnswer = call("GET", "/user", accessToken)

    /** HTTP status of the health endpoint, or null when the server cannot be reached (offline, reverse removed). */
    fun healthOrNull(): Int? = try {
        call("GET", "/health", accessToken = null).status
    } catch (e: IOException) {
        null
    }

    /**
     * Ends the stored session on the server only, as a logout on another device would (`scope=local` ends just this
     * session). Checks first that the access token is still far from expiry, so that afterwards only a server round
     * trip can find the session gone, then that the server now refuses the token.
     */
    fun revokeStoredSession() {
        val session = checkNotNull(storedSession()) { "No stored session to revoke" }
        val lifetime = session.expiresAt - Clock.System.now()
        assertTrue(
            "Access token expires in $lifetime; needs more than ${E2EConfig.MIN_TOKEN_LIFETIME}",
            lifetime > E2EConfig.MIN_TOKEN_LIFETIME,
        )
        val logout = call("POST", "/logout?scope=local", session.accessToken)
        assertEquals("POST /logout?scope=local answered $logout", 204, logout.status)
        val user = getUser(session.accessToken)
        assertEquals("GET /user after the revocation answered $user", 403, user.status)
    }

    /** Ends the session [accessToken] on the server, as the app's sign-out would. Best effort: an answer of "gone" is fine. */
    fun endSessionOnServer(accessToken: String) {
        runCatching { call("POST", "/logout?scope=local", accessToken) }
    }

    private fun call(method: String, path: String, accessToken: String?): GoTrueAnswer {
        val connection = URL(authUrl + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            accessToken?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            if (method == "POST") {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write("{}".toByteArray()) }
            }
            val status = connection.responseCode
            val body = (if (status >= 400) connection.errorStream else connection.inputStream)
                ?.use { it.readBytes().decodeToString() }
                .orEmpty()
            return GoTrueAnswer(status, errorCodeOf(body))
        } finally {
            connection.disconnect()
        }
    }

    private fun errorCodeOf(body: String): String? = runCatching {
        Json.parseToJsonElement(body).jsonObject["error_code"]?.jsonPrimitive?.contentOrNull
    }.getOrNull()

    private companion object {
        const val TIMEOUT_MS = 10_000
    }
}
