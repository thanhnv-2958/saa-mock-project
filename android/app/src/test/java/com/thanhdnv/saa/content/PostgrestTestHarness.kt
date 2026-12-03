package com.thanhdnv.saa.content

import com.thanhdnv.saa.auth.DeferredDeleteSessionManager
import com.thanhdnv.saa.auth.GoTrueHandler
import com.thanhdnv.saa.auth.InMemorySessionStore
import com.thanhdnv.saa.auth.SupabaseClientFactory
import com.thanhdnv.saa.auth.sampleSession
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout

/** Real PostgREST error bodies, as the local stack returns them. */
internal object PostgrestBody {
    const val JWT_EXPIRED = """{"code":"PGRST301","details":null,"hint":null,"message":"JWT expired"}"""
    const val SERVER_ERROR = """{"code":"XX000","details":null,"hint":null,"message":"internal error"}"""
}

/** A response whose body is not PostgREST JSON, e.g. a proxy or gateway answering instead of the API. */
internal fun rawResponse(status: HttpStatusCode, body: String, contentType: String): GoTrueHandler =
    { respond(body, status, headersOf(HttpHeaders.ContentType, contentType)) }

/** A signed-in client over a scripted PostgREST: [handler] answers every request, all are logged in [requests]. */
internal class PostgrestStack(handler: GoTrueHandler) {
    val requests = CopyOnWriteArrayList<HttpRequestData>()

    val client: SupabaseClient = SupabaseClientFactory.create(
        supabaseUrl = "http://supabase.test:54321",
        supabaseKey = "test-publishable-key",
        sessionManager = DeferredDeleteSessionManager(InMemorySessionStore(sampleSession(accessToken = ACCESS_TOKEN))),
        httpEngine = MockEngine(
            MockEngineConfig().apply {
                addHandler { request ->
                    requests += request
                    handler(request)
                }
            },
        ),
        enableLifecycleCallbacks = false,
    )
    val postgrest: Postgrest get() = client.postgrest

    /** Waits for the stored session to load, so requests carry the user's token. */
    suspend fun awaitSignedIn() {
        withTimeout(5.seconds) { client.auth.sessionStatus.first { it is SessionStatus.Authenticated } }
    }

    suspend fun close() = client.close()

    companion object {
        const val ACCESS_TOKEN = "user-access-token"
    }
}
