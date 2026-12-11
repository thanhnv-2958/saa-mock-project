package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.home.BlockState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * F005 FR-602 / F001 DEC-011 / BR-006 on All Kudos: a 401 on page 1 or a later page asks the session check and only a
 * confirmed rejection hands over to the F001 dialog (no popup, no toast); a session that is not ready fails without
 * sending; sign-out cancels every request and leaves nothing for the next session.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class KudosViewModelAllKudosSessionTest : KudosViewModelTestBase() {
    private fun KudosViewModel.list() = state.value.allKudosList

    @Test
    fun `a 401 with a confirmed rejection is SessionRejected, no popup, and the tab hands over to the F001 dialog`() =
        runTest(dispatcher) {
            auth.validationOutcome = AuthSessionState.Rejected(EMAIL)
            val vm = allKudosOpenedViewModel()
            kudos.allKudosPages.complete(LoadResult.Unauthorized)
            settle()

            assertEquals(BlockState.SessionRejected<List<KudosRecord>>(null), vm.list())
            assertFalse(vm.state.value.showAllKudosErrorPopup)
            assertTrue(vm.state.value.isSessionRejected)
            assertEquals(1, auth.validateCalls)
            val before = vm.state.value
            vm.onAllKudosPullToRefresh()
            vm.onAllKudosErrorRetry()
            vm.onAllKudosErrorClose()
            settle()
            assertEquals(before, vm.state.value)
        }

    @Test
    fun `a 401 while the session stays valid is an ordinary failure`() = runTest(dispatcher) {
        auth.validationOutcome = null
        val vm = allKudosOpenedViewModel()
        kudos.allKudosPages.complete(LoadResult.Unauthorized)
        settle()

        assertEquals(BlockState.Failed<List<KudosRecord>>(null), vm.list())
        assertTrue(vm.state.value.showAllKudosErrorPopup)
        assertEquals(1, auth.validateCalls)
    }

    @Test
    fun `a session that is not ready fails the page without sending it`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Boolean>()
        auth.readyGate = gate
        val vm = allKudosOpenedViewModel()
        gate.complete(false)
        settle()

        assertEquals(0, kudos.allKudosPages.calls)
        assertTrue(vm.state.value.showAllKudosErrorPopup)
    }

    @Test
    fun `sign-out resets the list and the tail, and the next session starts from nothing`() = runTest(dispatcher) {
        val vm = allKudosLoadedViewModel()
        vm.onAllKudosLoadMore()
        settle()
        assertEquals(AllKudosTail.LoadingMore, vm.state.value.allKudosTail)

        auth.sessionState.value = AuthSessionState.SignedOut
        settle()

        assertEquals(KudosState(), vm.state.value)
        assertEquals(0, kudos.allKudosPages.inFlight)
    }

    @Test
    fun `a session that is not ready fails the page like any failure`() = runTest(dispatcher) {
        val vm = allKudosLoadedViewModel()
        val events = collectEvents(vm)
        val gate = CompletableDeferred<Boolean>()
        auth.readyGate = gate

        vm.onAllKudosLoadMore()
        settle()
        gate.complete(false)
        settle()

        assertEquals(1, kudos.allKudosPages.calls)
        assertEquals(listOf(KudosEvent.AllKudosPageFailed), events)
        assertEquals(AllKudosTail.Idle, vm.state.value.allKudosTail)
    }

    @Test
    fun `a 401 with a confirmed rejection keeps the cards under the F001 dialog, no event`() = runTest(dispatcher) {
        auth.validationOutcome = AuthSessionState.Rejected(EMAIL)
        val first = allKudosRows(0, 10)
        val vm = allKudosLoadedViewModel(first)
        val events = collectEvents(vm)

        vm.onAllKudosLoadMore()
        settle()
        kudos.allKudosPages.complete(LoadResult.Unauthorized)
        settle()

        assertEquals(BlockState.SessionRejected(first), vm.state.value.allKudosList)
        assertEquals(AllKudosTail.Idle, vm.state.value.allKudosTail)
        assertTrue(vm.state.value.isSessionRejected)
        assertFalse(vm.state.value.showAllKudosErrorPopup)
        assertTrue(events.isEmpty())
    }

    @Test
    fun `a 401 while the session stays valid is an ordinary page failure`() = runTest(dispatcher) {
        val vm = allKudosLoadedViewModel()
        val events = collectEvents(vm)

        vm.onAllKudosLoadMore()
        settle()
        kudos.allKudosPages.complete(LoadResult.Unauthorized)
        settle()

        assertEquals(listOf(KudosEvent.AllKudosPageFailed), events)
        assertTrue(vm.state.value.allKudosList is BlockState.Loaded)
        assertEquals(1, auth.validateCalls)
    }

    @Test
    fun `sign-out while a page is in flight cancels it and no event is left for the next session`() = runTest(dispatcher) {
        val vm = allKudosLoadedViewModel()
        vm.onAllKudosLoadMore()
        settle()

        auth.sessionState.value = AuthSessionState.SignedOut
        settle()
        val events = collectEvents(vm)
        settle()

        assertEquals(0, kudos.allKudosPages.inFlight)
        assertEquals(KudosState(), vm.state.value)
        assertTrue(events.isEmpty())
    }

    @Test
    fun `a session rejected elsewhere drops a page in flight, so no toast queues under the F001 dialog`() = runTest(dispatcher) {
        val first = allKudosRows(0, 10)
        val vm = allKudosLoadedViewModel(first)
        val events = collectEvents(vm)
        vm.onAllKudosLoadMore()
        settle()

        auth.sessionState.value = AuthSessionState.Rejected(EMAIL)
        settle()

        assertEquals(0, kudos.allKudosPages.inFlight)
        assertEquals(AllKudosTail.Idle, vm.state.value.allKudosTail)
        assertEquals(first, (vm.list() as BlockState.Loaded).data)
        assertTrue(events.isEmpty())
    }
}
