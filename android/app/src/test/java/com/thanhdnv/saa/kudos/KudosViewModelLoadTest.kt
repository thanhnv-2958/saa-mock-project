package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.home.BlockState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * F005 SC-001 / SM-001: five blocks load on the first open of the tab, each on its own; one failure opens the
 * shared Close / Retry popup once nothing is still loading; Retry reloads only the failed blocks; pull reloads
 * behind the data.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class KudosViewModelLoadTest : KudosViewModelTestBase() {
    @Test
    fun `nothing loads before the tab is first opened`() = runTest(dispatcher) {
        val vm = newViewModel()

        assertEquals(KudosState(), vm.state.value)
        assertEquals(listOf(0, 0, 0, 0, 0), calls())
    }

    @Test
    fun `the first open loads the five blocks once, each with its own spinner`() = runTest(dispatcher) {
        val vm = openedViewModel()
        vm.onOpened()
        settle()

        assertEquals(listOf(1, 1, 1, 1, 1), calls())
        val loading = BlockState.Loading
        assertEquals(KudosState(loading, loading, loading, loading, loading), vm.state.value)
        assertEquals(listOf(KudosFilter()), kudos.highlightFilters)
        assertEquals(listOf(KudosFilter()), kudos.allKudosFilters)
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `each block shows its own data and both lists feed the hearts`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onOpened()
        settle()

        val state = vm.state.value
        assertEquals(BlockState.Loaded(highlightCards), state.highlight)
        assertEquals(BlockState.Loaded(newestCards), state.allKudos)
        assertEquals(BlockState.Loaded(sampleSpotlight), state.spotlight)
        assertEquals(BlockState.Loaded(sampleKudosStats), state.stats)
        assertEquals(BlockState.Loaded(sampleFilterOptions), state.filterOptions)
        assertEquals(HeartEntry(3, hearted = true, pending = false), state.hearts["kudos-2"])
        assertEquals(HeartEntry(0, hearted = false, pending = false), state.hearts["kudos-4"])
        assertEquals(setOf("kudos-1", "kudos-2", "kudos-3", "kudos-4"), state.hearts.keys)
        assertFalse(state.showErrorPopup || state.isRefreshing)
        assertEquals(listOf(1, 1, 1, 1, 1), calls())
    }

    @Test
    fun `empty lists are loaded, not failed`() = runTest(dispatcher) {
        val vm = openedViewModel()
        answerAll(highlight = emptyList(), newest = emptyList())
        settle()

        assertEquals(BlockState.Loaded(emptyList<KudosRecord>()), vm.state.value.highlight)
        assertEquals(BlockState.Loaded(emptyList<KudosRecord>()), vm.state.value.allKudos)
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `one failing block waits for the others, opens the popup, and Retry reloads only it`() = runTest(dispatcher) {
        val vm = openedViewModel()
        kudos.spotlight.complete(LoadResult.Failure)
        settle()
        assertEquals(BlockState.Failed<SpotlightData>(null), vm.state.value.spotlight)
        assertFalse(vm.state.value.showErrorPopup)

        kudos.highlight.complete(LoadResult.Success(highlightCards))
        kudos.allKudos.complete(LoadResult.Success(newestCards))
        kudos.stats.complete(LoadResult.Success(sampleKudosStats))
        kudos.filterOptions.complete(LoadResult.Success(sampleFilterOptions))
        settle()
        assertTrue(vm.state.value.showErrorPopup)
        assertEquals(BlockState.Loaded(highlightCards), vm.state.value.highlight)

        vm.onErrorRetry()
        settle()
        assertEquals(listOf(1, 1, 2, 1, 1), calls())
        assertEquals(BlockState.Loading, vm.state.value.spotlight)
        assertFalse(vm.state.value.showErrorPopup)

        kudos.spotlight.complete(LoadResult.Success(sampleSpotlight))
        settle()
        assertEquals(BlockState.Loaded(sampleSpotlight), vm.state.value.spotlight)
    }

    @Test
    fun `a filter options failure joins the popup and Close leaves it blank with the hint`() = runTest(dispatcher) {
        val vm = openedViewModel()
        kudos.highlight.complete(LoadResult.Success(highlightCards))
        kudos.allKudos.complete(LoadResult.Success(newestCards))
        kudos.spotlight.complete(LoadResult.Success(sampleSpotlight))
        kudos.stats.complete(LoadResult.Success(sampleKudosStats))
        kudos.filterOptions.complete(LoadResult.Failure)
        settle()
        assertTrue(vm.state.value.showErrorPopup)

        vm.onErrorClose()
        settle()

        assertEquals(BlockState.Dismissed, vm.state.value.filterOptions)
        assertEquals(BlockState.Loaded(highlightCards), vm.state.value.highlight)
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `after Close, pull reloads a blank block with a spinner, the others behind data`() = runTest(dispatcher) {
        val vm = openedViewModel()
        kudos.highlight.complete(LoadResult.Failure)
        kudos.allKudos.complete(LoadResult.Success(newestCards))
        kudos.spotlight.complete(LoadResult.Success(sampleSpotlight))
        kudos.stats.complete(LoadResult.Success(sampleKudosStats))
        kudos.filterOptions.complete(LoadResult.Success(sampleFilterOptions))
        settle()
        vm.onErrorClose()

        vm.onPullToRefresh()
        settle()

        assertEquals(listOf(2, 2, 2, 2, 2), calls())
        assertEquals(BlockState.Loading, vm.state.value.highlight)
        assertEquals(BlockState.Loaded(newestCards, refreshing = true), vm.state.value.allKudos)
        assertTrue(vm.state.value.isRefreshing)
    }

    @Test
    fun `pull refreshes every block behind its data and a failure keeps the old data`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onPullToRefresh()
        settle()
        assertEquals(listOf(2, 2, 2, 2, 2), calls())
        assertEquals(BlockState.Loaded(highlightCards, refreshing = true), vm.state.value.highlight)
        assertTrue(vm.state.value.isRefreshing)

        kudos.highlight.complete(LoadResult.Failure)
        kudos.allKudos.complete(LoadResult.Success(newestCards.take(1)))
        kudos.spotlight.complete(LoadResult.Success(sampleSpotlight))
        kudos.stats.complete(LoadResult.Success(sampleKudosStats))
        kudos.filterOptions.complete(LoadResult.Success(sampleFilterOptions))
        settle()
        assertEquals(BlockState.Failed(highlightCards), vm.state.value.highlight)
        assertEquals(BlockState.Loaded(newestCards.take(1)), vm.state.value.allKudos)
        assertTrue(vm.state.value.showErrorPopup)
        assertFalse(vm.state.value.isRefreshing)

        vm.onErrorClose()
        assertEquals(BlockState.Loaded(highlightCards), vm.state.value.highlight)
    }

    @Test
    fun `pull skips blocks that are still loading`() = runTest(dispatcher) {
        val vm = openedViewModel()
        vm.onPullToRefresh()
        settle()
        assertEquals(listOf(1, 1, 1, 1, 1), calls())

        kudos.highlight.complete(LoadResult.Success(highlightCards))
        settle()
        vm.onPullToRefresh()
        settle()
        assertEquals(listOf(2, 1, 1, 1, 1), calls())
    }

    @Test
    fun `opening while signed out loads nothing`() = runTest(dispatcher) {
        auth.sessionState.value = AuthSessionState.SignedOut
        val vm = newViewModel()
        vm.onOpened()
        settle()

        assertEquals(listOf(0, 0, 0, 0, 0), calls())
        assertEquals(KudosState(), vm.state.value)
    }
}
