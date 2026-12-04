package com.thanhdnv.saa.content

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.auth.AuthStack
import com.thanhdnv.saa.auth.FakeGoTrue
import com.thanhdnv.saa.auth.InMemorySessionStore
import com.thanhdnv.saa.auth.SUNNER_EMAIL
import com.thanhdnv.saa.auth.sampleSession
import com.thanhdnv.saa.awards.AwardsViewModel
import com.thanhdnv.saa.awards.SupabaseAwardRepository
import com.thanhdnv.saa.event.SupabaseEventRepository
import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.home.HomeViewModel
import com.thanhdnv.saa.home.isRunning
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.postgrest.postgrest
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Cold start with a stored session, on the real client. The SDK reads the stored session (the app then reports SignedIn
 * and the screens load at once) and writes it back before it holds the session in memory; on a device that write goes
 * through the Keystore and takes a while. A content request sent in that window carries the publishable key: PostgREST
 * runs it as role anon and RLS answers `200 []` (Home: load-error popup; Awards: empty list). The first content
 * request must carry the user's token.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ColdStartContentRequestTest {
    private val main = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val viewModels = ViewModelStore()
    private val bearers = ConcurrentHashMap<String, MutableList<String?>>()
    private val goTrue = FakeGoTrue().apply {
        table(
            "event",
            """[{"start_time":"2026-12-25T17:00:00+00:00","venue_vn":"Âu Cơ Art Center",
                "livestream_note_vn":"Phát trực tiếp"}]""",
        )
        table(
            "awards",
            """[{"id":"a1","image_key":"top_talent","name_vn":"Top Talent","description_vn":"Mô tả","quantity":10,
                "quantity_unit_vn":"Cá nhân","award_prizes":[]}]""",
        )
    }
    private val stored = InMemorySessionStore(sampleSession(accessToken = USER_TOKEN))
    private lateinit var stack: AuthStack

    @Before
    fun setUp() {
        Dispatchers.setMain(main)
        stack = AuthStack(SlowSavingStore(stored, SAVE_DURATION), goTrue) // the app process starts
    }

    @After
    fun tearDown() = runBlocking {
        viewModels.clear()
        stack.close()
        Dispatchers.resetMain()
        main.close()
    }

    @Test
    fun `Home's first event and awards requests carry the user's token`() = runBlocking {
        val home = viewModel {
            HomeViewModel(
                stack.repository,
                SupabaseEventRepository(stack.client.postgrest),
                SupabaseAwardRepository(stack.client.postgrest),
            )
        }
        withTimeout(TIMEOUT) { home.state.first { it.event.isRunning } }
        assertTrue("Home must start loading while the SDK still loads", stack.isInitializing())

        assertEquals("Bearer $USER_TOKEN", firstBearer("event"))
        assertEquals("Bearer $USER_TOKEN", firstBearer("awards"))
        val loaded = withTimeout(TIMEOUT) {
            home.state.first { it.event is BlockState.Loaded && it.awards is BlockState.Loaded }
        }
        assertFalse(loaded.showErrorPopup)
    }

    @Test
    fun `the Awards tab's first request carries the user's token`() = runBlocking {
        val awards = viewModel { AwardsViewModel(stack.repository, SupabaseAwardRepository(stack.client.postgrest)) }
        stack.awaitState(AuthSessionState.SignedIn(SUNNER_EMAIL))
        assertTrue("the tab must open while the SDK still loads", stack.isInitializing())

        withContext(main) { awards.onOpened() }

        assertEquals("Bearer $USER_TOKEN", firstBearer("awards"))
        val loaded = withTimeout(TIMEOUT) { awards.state.first { it.awards is BlockState.Loaded } }
        assertEquals(1, (loaded.awards as BlockState.Loaded).data.size)
    }

    /** A content table behind RLS `TO authenticated`: the user's token reads [rows], the publishable key reads none. */
    private fun FakeGoTrue.table(name: String, rows: String) {
        routes[name] = { request ->
            val bearer = request.headers[HttpHeaders.Authorization]
            bearers.computeIfAbsent(name) { CopyOnWriteArrayList() } += bearer
            val body = if (bearer == "Bearer $USER_TOKEN") rows else "[]"
            respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }
    }

    private suspend fun firstBearer(table: String): String? = withTimeout(TIMEOUT) {
        while (bearers[table].isNullOrEmpty()) delay(10)
        bearers.getValue(table).first()
    }

    private fun AuthStack.isInitializing() = client.auth.sessionStatus.value is SessionStatus.Initializing

    private inline fun <reified VM : ViewModel> viewModel(noinline create: () -> VM): VM =
        ViewModelProvider.create(viewModels, viewModelFactory { initializer { create() } })[VM::class]

    /** Storage whose writes take [saveDuration], like the Keystore-encrypted store on a device. */
    private class SlowSavingStore(private val delegate: SessionManager, private val saveDuration: Duration) :
        SessionManager by delegate {
        override suspend fun saveSession(session: UserSession) {
            delay(saveDuration)
            delegate.saveSession(session)
        }
    }

    private companion object {
        const val USER_TOKEN = "user-access-token"
        val SAVE_DURATION = 1.seconds
        val TIMEOUT = 5.seconds
    }
}
