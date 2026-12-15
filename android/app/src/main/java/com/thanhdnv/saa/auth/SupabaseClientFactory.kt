package com.thanhdnv.saa.auth

import android.util.Log
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.logging.LogLevel
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.resumable.MemoryResumableCache
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp

object SupabaseClientFactory {
    private const val TAG = "SupabaseClientFactory"

    /**
     * Builds the app's Supabase client with Auth, Postgrest and Storage. One client, so PostgREST and Storage calls carry the user's token.
     *
     * @param sessionManager where the session lives; the app passes the deferred-delete, encrypted stack.
     * @param enableLifecycleCallbacks pauses token refresh in the background. Needs the Android process
     *   lifecycle, so JVM tests turn it off.
     */
    fun create(
        supabaseUrl: String,
        supabaseKey: String,
        sessionManager: SessionManager,
        httpEngine: HttpClientEngine = OkHttp.create(),
        enableLifecycleCallbacks: Boolean = true,
    ): SupabaseClient {
        if (supabaseKey.isBlank()) {
            // Not fatal: the app runs, and every server call fails as a generic sign-in error until it is set.
            Log.e(TAG, "SUPABASE_PUBLISHABLE_KEY is blank. Set it in android/local.properties.")
        }
        return createSupabaseClient(supabaseUrl, supabaseKey) {
            this.httpEngine = httpEngine
            defaultLogLevel = LogLevel.WARNING // SDK debug logs print user details
            install(Auth) {
                this.sessionManager = sessionManager
                // ID-token sign-in never uses PKCE; the in-memory cache avoids another plaintext prefs file.
                codeVerifierCache = MemoryCodeVerifierCache()
                this.enableLifecycleCallbacks = enableLifecycleCallbacks
            }
            install(Postgrest)
            install(Storage) { // appended last: Auth and Postgrest keep their init order
                // Resumable uploads are never used here. The default cache is a SharedPreferences-backed Settings that
                // needs an Android context at first use (NPE in JVM tests) and would add a plaintext prefs file.
                resumable { cache = MemoryResumableCache() }
            }
        }
    }
}
