package com.thanhdnv.saa.home

import com.thanhdnv.saa.content.LoadResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The combined Close / Retry popup for loads that have no data to fall back on. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class HomeViewModelErrorPopupTest : HomeViewModelTestBase() {
    @Test
    fun `event fails and awards load, one popup, Retry reloads the event only`() = runTest(dispatcher) {
        val vm = enterShell()
        events.loads.complete(LoadResult.Failure)
        awards.loads.complete(LoadResult.Success(sampleAwards))
        settle()

        assertEquals(HomeState(BlockState.Failed(null), BlockState.Loaded(sampleAwards)), vm.state.value)
        assertTrue(vm.state.value.showErrorPopup)

        vm.onErrorRetry()
        settle()

        assertEquals(2, events.loads.calls)
        assertEquals(1, awards.loads.calls)
        assertEquals(HomeState(BlockState.Loading, BlockState.Loaded(sampleAwards)), vm.state.value)
        assertFalse(vm.state.value.showErrorPopup)

        events.loads.complete(LoadResult.Success(sampleEvent))
        settle()
        assertEquals(HomeState(BlockState.Loaded(sampleEvent), BlockState.Loaded(sampleAwards)), vm.state.value)
    }

    @Test
    fun `awards fail and the event loads, Retry reloads the awards only`() = runTest(dispatcher) {
        val vm = enterShell()
        events.loads.complete(LoadResult.Success(sampleEvent))
        awards.loads.complete(LoadResult.Failure)
        settle()

        vm.onErrorRetry()
        settle()

        assertEquals(1, events.loads.calls)
        assertEquals(2, awards.loads.calls)
        assertEquals(BlockState.Loading, vm.state.value.awards)
    }

    @Test
    fun `both fail, still one popup, and Retry reloads both`() = runTest(dispatcher) {
        val vm = enterShell()
        events.loads.complete(LoadResult.Failure)
        awards.loads.complete(LoadResult.Failure)
        settle()

        assertEquals(HomeState(BlockState.Failed(null), BlockState.Failed(null)), vm.state.value)
        assertTrue(vm.state.value.showErrorPopup)

        vm.onErrorRetry()
        settle()

        assertEquals(2, events.loads.calls)
        assertEquals(2, awards.loads.calls)
        assertEquals(HomeState(BlockState.Loading, BlockState.Loading), vm.state.value)
    }

    @Test
    fun `staggered failure waits for the slower block, then one popup covers both and Retry reloads both`() =
        runTest(dispatcher) {
            val vm = enterShell()
            events.loads.complete(LoadResult.Failure)
            settle()

            assertEquals(HomeState(BlockState.Failed(null), BlockState.Loading), vm.state.value)
            assertFalse(vm.state.value.showErrorPopup) // awards still runs: no popup yet, so no second one later

            awards.loads.complete(LoadResult.Failure)
            settle()

            assertEquals(HomeState(BlockState.Failed(null), BlockState.Failed(null)), vm.state.value)
            assertTrue(vm.state.value.showErrorPopup)

            vm.onErrorRetry()
            settle()

            assertEquals(2, events.loads.calls)
            assertEquals(2, awards.loads.calls)
            assertEquals(HomeState(BlockState.Loading, BlockState.Loading), vm.state.value)
            assertFalse(vm.state.value.showErrorPopup)
        }

    @Test
    fun `a failure waits for the slower block, which then succeeds, and the popup covers the failed one`() =
        runTest(dispatcher) {
            val vm = enterShell()
            events.loads.complete(LoadResult.Failure)
            settle()
            assertFalse(vm.state.value.showErrorPopup)

            awards.loads.complete(LoadResult.Success(sampleAwards))
            settle()

            assertEquals(HomeState(BlockState.Failed(null), BlockState.Loaded(sampleAwards)), vm.state.value)
            assertTrue(vm.state.value.showErrorPopup)
        }

    @Test
    fun `no popup while a refresh runs behind a failed block, it opens when the refresh ends`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onPullToRefresh()
        settle()
        events.loads.complete(LoadResult.Failure)
        settle()

        assertEquals(HomeState(BlockState.Failed(sampleEvent), BlockState.Loaded(sampleAwards, refreshing = true)), vm.state.value)
        assertFalse(vm.state.value.showErrorPopup)

        awards.loads.complete(LoadResult.Success(refreshedAwards))
        settle()

        assertTrue(vm.state.value.showErrorPopup)
    }

    @Test
    fun `Close without data leaves the block Dismissed and the other untouched`() = runTest(dispatcher) {
        val vm = enterShell()
        events.loads.complete(LoadResult.Failure)
        awards.loads.complete(LoadResult.Success(sampleAwards))
        settle()

        vm.onErrorClose()
        settle()

        assertEquals(HomeState(BlockState.Dismissed, BlockState.Loaded(sampleAwards)), vm.state.value)
        assertFalse(vm.state.value.showErrorPopup)
        assertEquals(1, events.loads.calls)
    }

    @Test
    fun `Close with both failed dismisses both`() = runTest(dispatcher) {
        val vm = enterShell()
        events.loads.complete(LoadResult.Failure)
        awards.loads.complete(LoadResult.Failure)
        settle()

        vm.onErrorClose()

        assertEquals(HomeState(BlockState.Dismissed, BlockState.Dismissed), vm.state.value)
    }

    @Test
    fun `Close while the other block is still loading, then it fails, shows the popup again`() = runTest(dispatcher) {
        val vm = enterShell()
        events.loads.complete(LoadResult.Failure)
        settle()
        vm.onErrorClose()
        assertEquals(HomeState(BlockState.Dismissed, BlockState.Loading), vm.state.value)

        awards.loads.complete(LoadResult.Failure)
        settle()

        assertEquals(HomeState(BlockState.Dismissed, BlockState.Failed(null)), vm.state.value)
        assertTrue(vm.state.value.showErrorPopup)
    }

    @Test
    fun `pull-to-refresh after Close retries the dismissed block, and a new failure pops up again`() =
        runTest(dispatcher) {
            val vm = enterShell()
            events.loads.complete(LoadResult.Failure)
            awards.loads.complete(LoadResult.Success(sampleAwards))
            settle()
            vm.onErrorClose()

            vm.onPullToRefresh()
            settle()
            assertEquals(HomeState(BlockState.Loading, BlockState.Loaded(sampleAwards, refreshing = true)), vm.state.value)

            events.loads.complete(LoadResult.Failure)
            awards.loads.complete(LoadResult.Success(sampleAwards))
            settle()

            assertEquals(HomeState(BlockState.Failed(null), BlockState.Loaded(sampleAwards)), vm.state.value)
            assertTrue(vm.state.value.showErrorPopup)
        }

    @Test
    fun `Retry and Close with nothing failed do nothing`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        val before = vm.state.value

        vm.onErrorRetry()
        vm.onErrorClose()
        settle()

        assertEquals(before, vm.state.value)
        assertEquals(1, events.loads.calls)
        assertEquals(1, awards.loads.calls)
    }
}
