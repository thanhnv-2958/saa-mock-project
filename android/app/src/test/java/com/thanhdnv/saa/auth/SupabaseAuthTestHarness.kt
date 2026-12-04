package com.thanhdnv.saa.auth

import android.content.Context
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.auth
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertNull

internal typealias GoTrueHandler = suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData

/** GoTrue endpoints the app calls, keyed by last path segment (+ grant type). */
internal object GoTrueRoute {
    const val ID_TOKEN = "token:id_token"
    const val REFRESH = "token:refresh_token"
    const val USER = "user"
    const val LOGOUT = "logout"
}

/** Real GoTrue bodies (legacy shape: supabase-kt sends no API-version header), as captured from the local stack. */
internal object GoTrueBody {
    const val SESSION = """{"access_token":"server-access-token","token_type":"bearer","expires_in":3600,
        "expires_at":1893456000,"refresh_token":"server-refresh-token",
        "user":{"id":"user-1","aud":"authenticated","role":"authenticated","email":"$SUNNER_EMAIL"}}"""
    const val USER = """{"id":"user-1","aud":"authenticated","role":"authenticated","email":"$SUNNER_EMAIL"}"""
    /** What the removed before-user-created domain hook answered; kept to prove the app no longer singles it out. */
    const val REMOVED_DOMAIN_HOOK_REJECTION =
        """{"code":403,"error_code":"unknown","msg":"DOMAIN_NOT_ALLOWED: Only @sun-asterisk.com accounts may sign in."}"""
    const val BAD_JWT = """{"code":403,"error_code":"bad_jwt","msg":"invalid JWT: unable to parse or verify signature"}"""
    const val UNAUTHORIZED = """{"code":401,"error_code":"no_authorization","msg":"This endpoint requires a valid Bearer token"}"""
    const val SESSION_NOT_FOUND =
        """{"code":403,"error_code":"session_not_found","msg":"Session from session_id claim in JWT does not exist"}"""
    const val USER_BANNED = """{"code":403,"error_code":"user_banned","msg":"User is banned"}"""
    const val REFRESH_REJECTED =
        """{"code":400,"error_code":"refresh_token_not_found","msg":"Invalid Refresh Token: Refresh Token Not Found"}"""
    const val RATE_LIMITED =
        """{"code":429,"error_code":"over_request_rate_limit","msg":"Request rate limit reached"}"""
    const val SERVER_ERROR = """{"code":500,"error_code":"unexpected_failure","msg":"Unexpected failure"}"""
}

internal fun jsonResponse(status: HttpStatusCode, body: String): GoTrueHandler =
    { respond(body, status, headersOf(HttpHeaders.ContentType, "application/json")) }

internal fun failWith(error: Throwable): GoTrueHandler = { throw error }

/** Scriptable GoTrue. Each stack gets a fresh engine over the same routes and request log. */
internal class FakeGoTrue {
    val routes = ConcurrentHashMap<String, GoTrueHandler>()
    val requests = CopyOnWriteArrayList<Pair<String, String>>() // route to body

    /** Where handlers run; set before the stack is built, e.g. to run them inside the caller's own frames. */
    var engineDispatcher: CoroutineDispatcher? = null

    fun calls(route: String) = requests.count { it.first == route }

    fun bodyOf(route: String) = requests.last { it.first == route }.second

    /** Waits until [route] has been requested [count] times, e.g. to act while that request is still in flight. */
    suspend fun awaitCalls(route: String, count: Int = 1, timeout: Duration = 5.seconds) {
        withTimeout(timeout) { while (calls(route) < count) delay(10) }
    }

    fun newEngine() = MockEngine(
        MockEngineConfig().apply {
            engineDispatcher?.let { dispatcher = it }
            addHandler { request ->
                val segment = request.url.encodedPath.substringAfterLast('/')
                val route = request.url.parameters["grant_type"]?.let { "$segment:$it" } ?: segment
                requests += route to request.body.toByteArray().decodeToString()
                val handler = routes[route] ?: error("No fake GoTrue route for $route")
                handler(request)
            }
        },
    )
}

internal class RecordingIdTokenProvider : GoogleIdTokenProvider {
    @Volatile var clearCalls = 0
        private set

    override suspend fun getIdToken(activityContext: Context, hashedNonce: String): String =
        error("The repository never opens the picker")

    override suspend fun clearCredentialState() {
        clearCalls++
    }
}

/**
 * One app process: client + repository over shared storage. Build another over the same storage = restart.
 * [sessionReadyWait] is how long a data load waits for the session (`awaitSessionReady`).
 */
internal class AuthStack(
    storage: SessionManager,
    goTrue: FakeGoTrue,
    sessionReadyWait: Duration = SupabaseAuthRepository.SESSION_READY_WAIT,
) {
    val manager = DeferredDeleteSessionManager(storage)
    val client: SupabaseClient = SupabaseClientFactory.create(
        supabaseUrl = "http://supabase.test:54321",
        supabaseKey = "test-publishable-key",
        sessionManager = manager,
        httpEngine = goTrue.newEngine(),
        enableLifecycleCallbacks = false, // needs the Android process lifecycle
    )
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val credentials = RecordingIdTokenProvider()
    val repository = SupabaseAuthRepository(client.auth, manager, credentials, scope, sessionReadyWait)

    suspend fun awaitState(expected: AuthSessionState, timeout: Duration = 5.seconds) {
        withTimeout(timeout) { repository.sessionState.first { it == expected } }
    }

    /** Fails if the state is not [expected] or leaves it within [window]: the state flow publishes asynchronously. */
    suspend fun assertStays(expected: AuthSessionState, window: Duration = 300.milliseconds) {
        val other = withTimeoutOrNull(window) { repository.sessionState.first { it != expected } }
        assertNull("state left $expected", other)
    }

    suspend fun close() {
        client.close()
        scope.cancel()
    }
}
