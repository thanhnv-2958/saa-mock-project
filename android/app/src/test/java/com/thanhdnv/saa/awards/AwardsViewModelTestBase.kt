package com.thanhdnv.saa.awards

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.home.FakeAwardRepository
import com.thanhdnv.saa.home.sampleAwards
import com.thanhdnv.saa.ui.home.FakeSessionAuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before

/** Shared setup: a signed-in session, a fake award repository whose answers the test controls, and a test Main. */
@OptIn(ExperimentalCoroutinesApi::class)
internal abstract class AwardsViewModelTestBase {
    protected val dispatcher = StandardTestDispatcher()
    protected val auth = FakeSessionAuthRepository(AuthSessionState.SignedIn(EMAIL))
    protected val awards = FakeAwardRepository()

    @Before
    fun setMain() = Dispatchers.setMain(dispatcher)

    @After
    fun resetMain() = Dispatchers.resetMain()

    /** The shell is up but the Awards tab was never opened. */
    protected fun TestScope.newViewModel(): AwardsViewModel = AwardsViewModel(auth, awards).also { advanceUntilIdle() }

    /** The Awards tab was opened for the first time: the request is in flight and nothing has answered yet. */
    protected fun TestScope.openedViewModel(): AwardsViewModel = newViewModel().also {
        it.onOpened()
        advanceUntilIdle()
    }

    /** The Awards tab was opened and loaded `sampleAwards`. */
    protected fun TestScope.loadedViewModel(): AwardsViewModel = openedViewModel().also {
        awards.loads.complete(LoadResult.Success(sampleAwards))
        advanceUntilIdle()
    }

    protected fun TestScope.settle() = advanceUntilIdle()

    protected companion object {
        const val EMAIL = "sunner@sun-asterisk.com"
        const val FIRST_ID = "award-top-talent"
        const val SECOND_ID = "award-mvp"
    }
}
