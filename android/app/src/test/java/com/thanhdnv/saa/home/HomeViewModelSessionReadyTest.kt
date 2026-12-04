package com.thanhdnv.saa.home

import com.thanhdnv.saa.auth.AuthSessionState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Both blocks wait for the client to hold the session before their requests (C-1). A session that is not ready in
 * time sends no request at all, since it would go out as anon: the load fails like a network failure.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class HomeViewModelSessionReadyTest : HomeViewModelTestBase() {
    private val ready = CompletableDeferred<Boolean>().also { auth.readyGate = it }

    @Test
    fun `both requests leave once the session is ready`() = runTest(dispatcher) {
        val vm = enterShell()
        assertEquals(HomeState(BlockState.Loading, BlockState.Loading), vm.state.value)
        assertEquals(0, events.loads.calls)
        assertEquals(0, awards.loads.calls)

        ready.complete(true)
        settle()

        assertEquals(1, events.loads.calls)
        assertEquals(1, awards.loads.calls)
    }

    @Test
    fun `a session not ready in time fails both blocks without a request, behind the popup`() = runTest(dispatcher) {
        val vm = enterShell()

        ready.complete(false)
        settle()

        assertEquals(HomeState(BlockState.Failed(null), BlockState.Failed(null)), vm.state.value)
        assertTrue(vm.state.value.showErrorPopup)
        assertEquals(0, events.loads.calls)
        assertEquals(0, awards.loads.calls)
        assertEquals(0, auth.validateCalls)
    }

    @Test
    fun `sign-out while waiting for the session sends nothing and resets to Idle`() = runTest(dispatcher) {
        val vm = enterShell()

        auth.sessionState.value = AuthSessionState.SignedOut
        settle()
        ready.complete(true)
        settle()

        assertEquals(HomeState(BlockState.Idle, BlockState.Idle), vm.state.value)
        assertEquals(0, events.loads.calls)
        assertEquals(0, awards.loads.calls)
    }
}
