package com.thanhdnv.saa.awards

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.home.BlockState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The award list waits for the client to hold the session before its request (C-1). Sent as anon it would read
 * `200 []` and show "no awards" as real data, so a session not ready in time fails the load instead (popup).
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class AwardsViewModelSessionReadyTest : AwardsViewModelTestBase() {
    private val ready = CompletableDeferred<Boolean>().also { auth.readyGate = it }

    @Test
    fun `the request leaves once the session is ready`() = runTest(dispatcher) {
        val vm = openedViewModel()
        assertEquals(BlockState.Loading, vm.state.value.awards)
        assertEquals(0, awards.loads.calls)

        ready.complete(true)
        settle()

        assertEquals(1, awards.loads.calls)
    }

    @Test
    fun `a session not ready in time fails the load without a request, behind the popup`() = runTest(dispatcher) {
        val vm = openedViewModel()

        ready.complete(false)
        settle()

        assertEquals(BlockState.Failed<List<AwardRecord>>(null), vm.state.value.awards)
        assertTrue(vm.state.value.showErrorPopup)
        assertEquals(0, awards.loads.calls)
        assertEquals(0, auth.validateCalls)
    }

    @Test
    fun `sign-out while waiting for the session sends nothing and resets data and selection`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.openAt(SECOND_ID)
        vm.onOpened()
        settle()

        auth.sessionState.value = AuthSessionState.SignedOut
        settle()
        ready.complete(true)
        settle()

        assertEquals(AwardsState(BlockState.Idle, AwardsSelection()), vm.state.value)
        assertEquals(0, awards.loads.calls)
    }
}
