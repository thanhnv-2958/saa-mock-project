package com.thanhdnv.saa.awards

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.home.refreshedAwards
import com.thanhdnv.saa.home.sampleAwards
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** F004 SM-001 for the Awards copy: own load on first open, popup, Close, Retry and pull-to-refresh (A7-A9, SC-009). */
@OptIn(ExperimentalCoroutinesApi::class)
internal class AwardsViewModelLoadTest : AwardsViewModelTestBase() {
    @Test
    fun `nothing loads before the Awards tab is opened`() = runTest(dispatcher) {
        val vm = newViewModel()

        assertEquals(AwardsState(BlockState.Idle, AwardsSelection()), vm.state.value)
        assertEquals(0, awards.loads.calls)
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `the first open loads once, spinner then data`() = runTest(dispatcher) {
        val vm = openedViewModel()
        assertEquals(BlockState.Loading, vm.state.value.awards)
        assertEquals(1, awards.loads.calls)

        awards.loads.complete(LoadResult.Success(sampleAwards))
        settle()

        assertEquals(BlockState.Loaded(sampleAwards), vm.state.value.awards)
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `opening again while loading, after loading or after rotation does not reload`() = runTest(dispatcher) {
        val vm = openedViewModel()
        vm.onOpened()
        settle()
        awards.loads.complete(LoadResult.Success(sampleAwards))
        settle()

        vm.onOpened() // tab switched back, or the route recomposed after rotation: same Activity-scoped instance
        vm.onOpened()
        settle()

        assertEquals(1, awards.loads.calls)
        assertEquals(BlockState.Loaded(sampleAwards), vm.state.value.awards)
    }

    @Test
    fun `opening without a signed-in session does not load`() = runTest(dispatcher) {
        listOf(AuthSessionState.Loading, AuthSessionState.SignedOut, AuthSessionState.Rejected(EMAIL)).forEach {
            auth.sessionState.value = it
            val vm = newViewModel()
            vm.onOpened()
            settle()

            assertEquals(BlockState.Idle, vm.state.value.awards)
        }
        assertEquals(0, awards.loads.calls)
    }

    @Test
    fun `an empty list is loaded data, not an error`() = runTest(dispatcher) {
        val vm = openedViewModel()
        awards.loads.complete(LoadResult.Success(emptyList()))
        settle()

        assertEquals(BlockState.Loaded(emptyList<AwardRecord>()), vm.state.value.awards)
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `a failed first load opens the popup, and Close leaves the area blank with the hint`() = runTest(dispatcher) {
        val vm = openedViewModel()
        awards.loads.complete(LoadResult.Failure)
        settle()
        assertEquals(BlockState.Failed<List<AwardRecord>>(null), vm.state.value.awards)
        assertTrue(vm.state.value.showErrorPopup)

        vm.onErrorClose()

        assertEquals(BlockState.Dismissed, vm.state.value.awards)
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `pull with data refreshes behind it and replaces the data`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onPullToRefresh()
        settle()
        assertEquals(BlockState.Loaded(sampleAwards, refreshing = true), vm.state.value.awards)

        awards.loads.complete(LoadResult.Success(refreshedAwards))
        settle()

        assertEquals(BlockState.Loaded(refreshedAwards), vm.state.value.awards)
        assertEquals(2, awards.loads.calls)
    }

    @Test
    fun `a failed refresh keeps the data behind the popup, and Close keeps it without the hint`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onPullToRefresh()
        settle()
        awards.loads.complete(LoadResult.Failure)
        settle()
        assertEquals(BlockState.Failed(sampleAwards), vm.state.value.awards)
        assertTrue(vm.state.value.showErrorPopup)

        vm.onErrorClose()

        assertEquals(BlockState.Loaded(sampleAwards), vm.state.value.awards)
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `pull is ignored before the first open, while loading and while refreshing`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onPullToRefresh()
        settle()
        assertEquals(BlockState.Idle, vm.state.value.awards)
        assertEquals(0, awards.loads.calls)

        vm.onOpened()
        settle()
        vm.onPullToRefresh()
        settle()
        assertEquals(1, awards.loads.calls)

        awards.loads.complete(LoadResult.Success(sampleAwards))
        settle()
        vm.onPullToRefresh()
        vm.onPullToRefresh()
        settle()
        assertEquals(2, awards.loads.calls)
        assertEquals(1, awards.loads.inFlight)
    }

    @Test
    fun `pull after Close without data shows the spinner and loads again`() = runTest(dispatcher) {
        val vm = openedViewModel()
        awards.loads.complete(LoadResult.Failure)
        settle()
        vm.onErrorClose()

        vm.onPullToRefresh()
        settle()

        assertEquals(BlockState.Loading, vm.state.value.awards)
        assertEquals(2, awards.loads.calls)
    }

    @Test
    fun `Retry reloads only a failed load`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onErrorRetry()
        settle()
        assertEquals(1, awards.loads.calls)

        vm.onPullToRefresh()
        settle()
        awards.loads.complete(LoadResult.Failure)
        settle()
        vm.onErrorRetry()
        settle()
        assertEquals(3, awards.loads.calls)
        assertEquals(BlockState.Loaded(sampleAwards, refreshing = true), vm.state.value.awards)
        assertFalse(vm.state.value.showErrorPopup)

        awards.loads.complete(LoadResult.Success(refreshedAwards))
        settle()
        assertEquals(BlockState.Loaded(refreshedAwards), vm.state.value.awards)
    }

    @Test
    fun `Retry after a failed first load shows the spinner again`() = runTest(dispatcher) {
        val vm = openedViewModel()
        awards.loads.complete(LoadResult.Failure)
        settle()

        vm.onErrorRetry()
        settle()

        assertEquals(BlockState.Loading, vm.state.value.awards)
        assertEquals(2, awards.loads.calls)
    }
}
