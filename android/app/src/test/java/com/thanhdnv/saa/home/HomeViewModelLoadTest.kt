package com.thanhdnv.saa.home

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.awards.AwardRecord
import com.thanhdnv.saa.content.LoadResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class HomeViewModelLoadTest : HomeViewModelTestBase() {
    @Test
    fun `nothing loads before the shell is entered`() = runTest(dispatcher) {
        val vm = newViewModel()

        assertEquals(HomeState(BlockState.Idle, BlockState.Idle), vm.state.value)
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `first signed-in entry loads both blocks once, spinner then data`() = runTest(dispatcher) {
        val vm = enterShell()

        assertEquals(HomeState(BlockState.Loading, BlockState.Loading), vm.state.value)
        assertEquals(1, events.loads.calls)
        assertEquals(1, awards.loads.calls)

        events.loads.complete(LoadResult.Success(sampleEvent))
        settle()
        assertEquals(HomeState(BlockState.Loaded(sampleEvent), BlockState.Loading), vm.state.value)

        awards.loads.complete(LoadResult.Success(sampleAwards))
        settle()
        assertEquals(HomeState(BlockState.Loaded(sampleEvent), BlockState.Loaded(sampleAwards)), vm.state.value)
    }

    @Test
    fun `an empty awards list is loaded data, not an error`() = runTest(dispatcher) {
        val vm = enterShell()

        events.loads.complete(LoadResult.Success(sampleEvent))
        awards.loads.complete(LoadResult.Success(emptyList()))
        settle()

        assertEquals(BlockState.Loaded(emptyList<AwardRecord>()), vm.state.value.awards)
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `reading the state again or a session echo does not reload`() = runTest(dispatcher) {
        val vm = loadedViewModel()

        auth.sessionState.value = AuthSessionState.SignedIn(EMAIL) // same value: StateFlow drops it
        settle()
        vm.state.value
        settle()

        assertEquals(1, events.loads.calls)
        assertEquals(1, awards.loads.calls)
    }

    @Test
    fun `the app start order Loading then SignedIn loads once the session is known`() = runTest(dispatcher) {
        auth.sessionState.value = AuthSessionState.Loading
        val vm = newViewModel()
        settle()
        assertEquals(0, events.loads.calls)

        auth.sessionState.value = AuthSessionState.SignedIn(EMAIL)
        settle()

        assertEquals(1, events.loads.calls)
        assertEquals(1, awards.loads.calls)
        assertEquals(HomeState(BlockState.Loading, BlockState.Loading), vm.state.value)
    }

    @Test
    fun `sign-out resets to Idle and cancels requests in flight`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onPullToRefresh()
        settle()
        assertEquals(1, events.loads.inFlight)

        auth.sessionState.value = AuthSessionState.SignedOut
        settle()

        assertEquals(HomeState(BlockState.Idle, BlockState.Idle), vm.state.value)
        assertEquals(0, events.loads.inFlight)
        assertEquals(0, awards.loads.inFlight)
    }

    @Test
    fun `a later sign-in loads again and shows nothing of the previous session`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        auth.sessionState.value = AuthSessionState.SignedOut
        settle()

        auth.sessionState.value = AuthSessionState.SignedIn("other@sun-asterisk.com")
        settle()

        assertEquals(HomeState(BlockState.Loading, BlockState.Loading), vm.state.value)
        assertEquals(2, events.loads.calls)
        assertEquals(2, awards.loads.calls)
    }

    @Test
    fun `a rejected session at start loads nothing, and signing out of it stays Idle`() = runTest(dispatcher) {
        auth.sessionState.value = AuthSessionState.Rejected(EMAIL)
        val vm = newViewModel()
        settle()
        assertEquals(0, events.loads.calls)
        assertEquals(0, awards.loads.calls)

        auth.sessionState.value = AuthSessionState.SignedOut
        settle()

        assertEquals(HomeState(BlockState.Idle, BlockState.Idle), vm.state.value)
    }

    @Test
    fun `the session turning Rejected after a load keeps the data and does not reload`() = runTest(dispatcher) {
        val vm = loadedViewModel()

        auth.sessionState.value = AuthSessionState.Rejected(EMAIL)
        settle()

        assertEquals(HomeState(BlockState.Loaded(sampleEvent), BlockState.Loaded(sampleAwards)), vm.state.value)
        assertEquals(1, events.loads.calls)
    }
}
