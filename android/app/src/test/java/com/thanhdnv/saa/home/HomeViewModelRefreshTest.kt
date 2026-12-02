package com.thanhdnv.saa.home

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.content.LoadResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pull-to-refresh and the cases where old data is on screen: it is kept through the reload and any failure. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class HomeViewModelRefreshTest : HomeViewModelTestBase() {
    @Test
    fun `pull reloads both blocks and keeps the content while refreshing`() = runTest(dispatcher) {
        val vm = loadedViewModel()

        vm.onPullToRefresh()
        settle()

        assertEquals(
            HomeState(BlockState.Loaded(sampleEvent, refreshing = true), BlockState.Loaded(sampleAwards, refreshing = true)),
            vm.state.value,
        )
        assertEquals(2, events.loads.calls)
        assertEquals(2, awards.loads.calls)

        events.loads.complete(LoadResult.Success(refreshedEvent))
        awards.loads.complete(LoadResult.Success(refreshedAwards))
        settle()
        assertEquals(HomeState(BlockState.Loaded(refreshedEvent), BlockState.Loaded(refreshedAwards)), vm.state.value)
    }

    @Test
    fun `a failed refresh keeps the old data behind the popup, and Close leaves it with no hint`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onPullToRefresh()
        settle()

        events.loads.complete(LoadResult.Failure)
        awards.loads.complete(LoadResult.Success(refreshedAwards))
        settle()

        assertEquals(HomeState(BlockState.Failed(sampleEvent), BlockState.Loaded(refreshedAwards)), vm.state.value)
        assertTrue(vm.state.value.showErrorPopup)

        vm.onErrorClose()
        assertEquals(HomeState(BlockState.Loaded(sampleEvent), BlockState.Loaded(refreshedAwards)), vm.state.value)
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `Retry after a failed refresh reloads that block and keeps its old data meanwhile`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onPullToRefresh()
        settle()
        events.loads.complete(LoadResult.Failure)
        awards.loads.complete(LoadResult.Success(refreshedAwards))
        settle()

        vm.onErrorRetry()
        settle()

        assertEquals(
            HomeState(BlockState.Loaded(sampleEvent, refreshing = true), BlockState.Loaded(refreshedAwards)),
            vm.state.value,
        )
        assertEquals(3, events.loads.calls)
        assertEquals(2, awards.loads.calls)

        events.loads.complete(LoadResult.Success(refreshedEvent))
        settle()
        assertEquals(HomeState(BlockState.Loaded(refreshedEvent), BlockState.Loaded(refreshedAwards)), vm.state.value)
    }

    @Test
    fun `both blocks failing during a refresh give one popup and both keep their data`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onPullToRefresh()
        settle()
        events.loads.complete(LoadResult.Failure)
        awards.loads.complete(LoadResult.Failure)
        settle()

        assertEquals(HomeState(BlockState.Failed(sampleEvent), BlockState.Failed(sampleAwards)), vm.state.value)
        assertTrue(vm.state.value.showErrorPopup)

        vm.onErrorClose()
        assertEquals(HomeState(BlockState.Loaded(sampleEvent), BlockState.Loaded(sampleAwards)), vm.state.value)
    }

    @Test
    fun `pull while the first load runs is ignored`() = runTest(dispatcher) {
        val vm = enterShell()

        vm.onPullToRefresh()
        settle()

        assertEquals(1, events.loads.calls)
        assertEquals(1, awards.loads.calls)
        assertEquals(HomeState(BlockState.Loading, BlockState.Loading), vm.state.value)
    }

    @Test
    fun `pull while a refresh runs is ignored, even when only one block is still running`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onPullToRefresh()
        settle()

        vm.onPullToRefresh()
        awards.loads.complete(LoadResult.Success(refreshedAwards))
        settle()
        vm.onPullToRefresh() // the event block is still refreshing
        settle()

        assertEquals(2, events.loads.calls)
        assertEquals(2, awards.loads.calls)
    }

    @Test
    fun `pull before the shell is entered is ignored`() = runTest(dispatcher) {
        auth.sessionState.value = AuthSessionState.SignedOut
        val vm = newViewModel()
        settle()

        vm.onPullToRefresh()
        settle()

        assertEquals(0, events.loads.calls)
        assertEquals(HomeState(BlockState.Idle, BlockState.Idle), vm.state.value)
    }

    @Test
    fun `pull with the popup open reloads both blocks`() = runTest(dispatcher) {
        val vm = enterShell()
        events.loads.complete(LoadResult.Failure)
        awards.loads.complete(LoadResult.Success(sampleAwards))
        settle()

        vm.onPullToRefresh()
        settle()

        assertEquals(2, events.loads.calls)
        assertEquals(2, awards.loads.calls)
        assertFalse(vm.state.value.showErrorPopup)
    }
}
