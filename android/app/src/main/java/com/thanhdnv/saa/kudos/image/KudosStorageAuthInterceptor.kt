package com.thanhdnv.saa.kudos.image

import android.util.Log
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds `Authorization: Bearer <session access token>` to requests for objects of the private `kudos-images` bucket on
 * the configured Supabase host only (F005 INT-003): same scheme, host and port, path strictly under the bucket root. Any
 * other URL, or no session, goes out untouched, so the token never leaves for another host; an image sent without a
 * token simply fails and its tile stays grey (BR-017). No `apikey`: the Storage gateway serves on the Bearer alone.
 *
 * [accessToken] is read on every request, so a refreshed token is used at once without rebuilding the loader. The token
 * is never logged. This is an application interceptor: OkHttp itself drops Authorization on a redirect to another host.
 */
internal class KudosStorageAuthInterceptor(
    supabaseUrl: String,
    private val accessToken: () -> String?,
) : Interceptor {
    /** Null when [supabaseUrl] is not an http(s) URL: then no request ever gets the token. */
    private val bucketRoot: HttpUrl? = kudosImagesRoot(supabaseUrl).toHttpUrlOrNull()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!isKudosImage(request.url)) return chain.proceed(request)
        val token = currentToken() ?: return chain.proceed(request)
        return chain.proceed(request.newBuilder().header(AUTHORIZATION, "Bearer $token").build())
    }

    private fun isKudosImage(url: HttpUrl): Boolean {
        val root = bucketRoot ?: return false
        return url.scheme == root.scheme &&
            url.host == root.host &&
            url.port == root.port &&
            url.encodedPath.length > root.encodedPath.length &&
            url.encodedPath.startsWith(root.encodedPath)
    }

    /**
     * Never throws: Coil runs this on OkHttp's async path, which rethrows a non-IO exception on its dispatcher thread
     * and would crash the app. A failed read sends the request without a token (grey tile).
     */
    private fun currentToken(): String? = try {
        accessToken()?.takeIf { it.isNotBlank() }
    } catch (e: Exception) {
        Log.w(TAG, "Reading the session token failed: ${e.javaClass.simpleName}")
        null
    }

    private companion object {
        const val TAG = "KudosStorageAuth"
        const val AUTHORIZATION = "Authorization"
    }
}
