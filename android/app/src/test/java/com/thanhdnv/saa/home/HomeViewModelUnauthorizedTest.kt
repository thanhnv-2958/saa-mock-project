package com.thanhdnv.saa.home

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.content.LoadResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A 401 asks the session check; only a session that really became Rejected is routed to the F001 dialog. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class HomeViewModelUnauthorizedTest : HomeViewModelTestBase() {
    private val rejected = AuthSessionState.Rejected(EMAIL)

    @Test
    fun `401 with a confirmed rejection marks SessionRejected and shows no popup`() = runTest(dispatcher) {
        auth.validationOutcome = rejected
        val vm = enterShell()

        events.loads.complete(LoadResult.Unauthorized)
        awards.loads.complete(LoadResult.Success(sampleAwards))
        settle()

        assertEquals(HomeState(BlockState.SessionRejected(null), BlockState.Loaded(sampleAwards)), vm.state.value)
        assertFalse(vm.state.value.showErrorPopup)
        assertEquals(1, auth.validateCalls)
    }

    @Test
    fun `401 while the session stays valid falls back to the normal popup, and Retry works`() = runTest(dispatcher) {
        auth.validationOutcome = null // token was only stale, or offline: the session is unchanged
        val vm = enterShell()

        events.loads.complete(LoadResult.Unauthorized)
        awards.loads.complete(LoadResult.Success(sampleAwards))
        settle()

        assertEquals(HomeState(BlockState.Failed(null), BlockState.Loaded(sampleAwards)), vm.state.value)
        assertTrue(vm.state.value.showErrorPopup)
        assertEquals(1, auth.validateCalls)

        vm.onErrorRetry()
        settle()
        events.loads.complete(LoadResult.Success(sampleEvent))
        settle()
        assertEquals(HomeState(BlockState.Loaded(sampleEvent), BlockState.Loaded(sampleAwards)), vm.state.value)
        assertEquals(1, auth.validateCalls)
    }

    @Test
    fun `401 during a refresh with stale data keeps the data, shows no popup`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        auth.validationOutcome = rejected
        vm.onPullToRefresh()
        settle()

        events.loads.complete(LoadResult.Unauthorized)
        awards.loads.complete(LoadResult.Success(refreshedAwards))
        settle()

        assertEquals(
            HomeState(BlockState.SessionRejected(sampleEvent), BlockState.Loaded(refreshedAwards)),
            vm.state.value,
        )
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `401 during a refresh without a confirmed rejection keeps the stale data behind the popup`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onPullToRefresh()
        settle()
        events.loads.complete(LoadResult.Unauthorized)
        awards.loads.complete(LoadResult.Success(refreshedAwards))
        settle()

        assertEquals(HomeState(BlockState.Failed(sampleEvent), BlockState.Loaded(refreshedAwards)), vm.state.value)
        assertTrue(vm.state.value.showErrorPopup)
    }

    @Test
    fun `both blocks answering 401 ask the session check once`() = runTest(dispatcher) {
        auth.validationOutcome = rejected
        val vm = enterShell()

        events.loads.complete(LoadResult.Unauthorized)
        awards.loads.complete(LoadResult.Unauthorized)
        settle()

        assertEquals(HomeState(BlockState.SessionRejected(null), BlockState.SessionRejected(null)), vm.state.value)
        assertEquals(1, auth.validateCalls)
    }

    @Test
    fun `no popup stacks on the expired dialog when the other block failed for another reason`() = runTest(dispatcher) {
        auth.validationOutcome = rejected
        val vm = enterShell()

        events.loads.complete(LoadResult.Unauthorized)
        awards.loads.complete(LoadResult.Failure)
        settle()

        assertEquals(HomeState(BlockState.SessionRejected(null), BlockState.Failed(null)), vm.state.value)
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `pull and Retry do nothing while the session is rejected`() = runTest(dispatcher) {
        auth.validationOutcome = rejected
        val vm = enterShell()
        events.loads.complete(LoadResult.Unauthorized)
        awards.loads.complete(LoadResult.Failure)
        settle()

        vm.onPullToRefresh()
        vm.onErrorRetry()
        vm.onErrorClose()
        settle()

        assertEquals(1, events.loads.calls)
        assertEquals(1, awards.loads.calls)
        assertEquals(HomeState(BlockState.SessionRejected(null), BlockState.Failed(null)), vm.state.value)
    }

    @Test
    fun `OK on the expired dialog ends the session and resets Home to Idle`() = runTest(dispatcher) {
        auth.validationOutcome = rejected
        val vm = loadedViewModel()
        vm.onPullToRefresh()
        settle()
        events.loads.complete(LoadResult.Unauthorized)
        awards.loads.complete(LoadResult.Success(refreshedAwards))
        settle()

        auth.sessionState.value = AuthSessionState.SignedOut
        settle()

        assertEquals(HomeState(BlockState.Idle, BlockState.Idle), vm.state.value)
    }

    @Test
    fun `sign-out while the session check runs drops the result`() = runTest(dispatcher) {
        val vm = enterShell()
        events.loads.complete(LoadResult.Unauthorized)
        awards.loads.complete(LoadResult.Success(sampleAwards))
        auth.sessionState.value = AuthSessionState.SignedOut
        settle()

        assertEquals(HomeState(BlockState.Idle, BlockState.Idle), vm.state.value)
    }
}
