package com.thanhdnv.saa.home

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.ui.home.FakeSessionAuthRepository
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before

/** Shared setup: a signed-in session, fake repositories whose answers the test controls, and a test Main. */
@OptIn(ExperimentalCoroutinesApi::class)
internal abstract class HomeViewModelTestBase {
    protected val dispatcher = StandardTestDispatcher()
    protected val auth = FakeSessionAuthRepository(AuthSessionState.SignedIn(EMAIL))
    protected val events = FakeEventRepository()
    protected val awards = FakeAwardRepository()

    @Before
    fun setMain() = Dispatchers.setMain(dispatcher)

    @After
    fun resetMain() = Dispatchers.resetMain()

    protected fun newViewModel(clock: Clock = Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC)) =
        HomeViewModel(auth, events, awards, clock)

    /** The shell is entered: both requests are in flight and nothing has answered yet. */
    protected fun TestScope.enterShell(): HomeViewModel = newViewModel().also { advanceUntilIdle() }

    /** The shell is entered and both blocks loaded `sampleEvent` / `sampleAwards`. */
    protected fun TestScope.loadedViewModel(): HomeViewModel = enterShell().also {
        events.loads.complete(LoadResult.Success(sampleEvent))
        awards.loads.complete(LoadResult.Success(sampleAwards))
        advanceUntilIdle()
    }

    protected fun TestScope.settle() = advanceUntilIdle()

    protected companion object {
        const val EMAIL = "sunner@sun-asterisk.com"
    }
}
