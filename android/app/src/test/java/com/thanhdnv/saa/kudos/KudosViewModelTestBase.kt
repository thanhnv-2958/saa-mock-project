package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.ui.home.FakeSessionAuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before

/** Shared setup: a signed-in session, fake Kudos reads and heart writes the test answers, and a test Main. */
@OptIn(ExperimentalCoroutinesApi::class)
internal abstract class KudosViewModelTestBase {
    protected val dispatcher = StandardTestDispatcher()
    protected val auth = FakeSessionAuthRepository(AuthSessionState.SignedIn(EMAIL))
    protected val kudos = FakeKudosRepository()
    protected val hearts = FakeKudosHeartRepository()

    @Before
    fun setMain() = Dispatchers.setMain(dispatcher)

    @After
    fun resetMain() = Dispatchers.resetMain()

    /** The shell is up but the Kudos tab was never opened. */
    protected fun TestScope.newViewModel(): KudosViewModel =
        KudosViewModel(auth, kudos, hearts).also { advanceUntilIdle() }

    /** The Kudos tab was opened for the first time: five requests are in flight and nothing has answered yet. */
    protected fun TestScope.openedViewModel(): KudosViewModel = newViewModel().also {
        it.onOpened()
        advanceUntilIdle()
    }

    /** The Kudos tab was opened and every block loaded the samples. */
    protected fun TestScope.loadedViewModel(): KudosViewModel = openedViewModel().also {
        answerAll()
        advanceUntilIdle()
    }

    /** The All Kudos screen was opened (the tap): its first page request is in flight and nothing has answered yet. */
    protected fun TestScope.allKudosOpenedViewModel(): KudosViewModel = newViewModel().also {
        it.onAllKudosOpened()
        advanceUntilIdle()
    }

    /** All Kudos shows [firstPage] (10 rows by default: a full page, so the tail is idle). */
    protected fun TestScope.allKudosLoadedViewModel(firstPage: List<KudosRecord> = allKudosRows(0, 10)): KudosViewModel =
        allKudosOpenedViewModel().also {
            kudos.allKudosPages.complete(LoadResult.Success(firstPage))
            advanceUntilIdle()
        }

    /** The detail of [id] was opened (the tap): its read is in flight and nothing has answered yet. */
    protected fun TestScope.kudoDetailOpenedViewModel(id: String = DETAIL_ID): KudosViewModel = newViewModel().also {
        it.onKudoDetailOpened(id)
        advanceUntilIdle()
    }

    /** The detail shows [detail] (kudos-1 with two images by default). */
    protected fun TestScope.kudoDetailLoadedViewModel(detail: KudoDetailData = sampleKudoDetail()): KudosViewModel =
        kudoDetailOpenedViewModel(detail.record.id).also {
            kudos.kudoDetail.complete(LoadResult.Success(detail))
            advanceUntilIdle()
        }

    /** Answers the oldest request of every block with success. */
    protected fun answerAll(highlight: List<KudosRecord> = highlightCards, newest: List<KudosRecord> = newestCards) {
        kudos.highlight.complete(LoadResult.Success(highlight))
        kudos.allKudos.complete(LoadResult.Success(newest))
        kudos.spotlight.complete(LoadResult.Success(sampleSpotlight))
        kudos.stats.complete(LoadResult.Success(sampleKudosStats))
        kudos.filterOptions.complete(LoadResult.Success(sampleFilterOptions))
    }

    /** Requests sent so far, per block: Highlight, All Kudos, Spotlight, stats, filter options. */
    protected fun calls() = listOf(
        kudos.highlight.calls,
        kudos.allKudos.calls,
        kudos.spotlight.calls,
        kudos.stats.calls,
        kudos.filterOptions.calls,
    )

    /** Every event the ViewModel sends from now on, collected (eagerly) the way the route does. */
    protected fun TestScope.collectEvents(vm: KudosViewModel): List<KudosEvent> = mutableListOf<KudosEvent>().also {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(it) }
    }

    protected fun TestScope.settle() = advanceUntilIdle()

    protected companion object {
        const val EMAIL = "sunner@example.invalid"
        const val HASHTAG = "hashtag-1"
        const val OTHER_HASHTAG = "hashtag-2"
        const val DEPARTMENT = "CEVC1"
        const val DETAIL_ID = "kudos-1"

        val highlightCards = listOf(
            sampleKudosRecord(id = "kudos-1", heartsCount = 5),
            sampleKudosRecord(id = "kudos-2", heartsCount = 3, heartedByMe = true),
            sampleKudosRecord(id = "kudos-3", heartsCount = 1),
        )
        val newestCards = listOf(
            sampleKudosRecord(id = "kudos-3", heartsCount = 1),
            sampleKudosRecord(id = "kudos-4", heartsCount = 0, sentByMe = true),
        )
    }
}

/** [count] All Kudos rows, newest first, numbered from [from]: ids and times are unique and in feed order. */
internal fun allKudosRows(from: Int, count: Int): List<KudosRecord> = List(count) {
    sampleKudosRecord(id = "all-${from + it}", createdAt = sampleKudosTime.minusMinutes((from + it).toLong()))
}
