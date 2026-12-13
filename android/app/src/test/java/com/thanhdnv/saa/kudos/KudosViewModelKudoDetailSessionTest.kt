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
 * F005 FR-602 / F001 DEC-011 / BR-006 on the detail: a 401 asks the session check and only a confirmed rejection hands
 * over to the F001 dialog (no popup); a session that is not ready fails without sending; sign-out drops the Kudos.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class KudosViewModelKudoDetailSessionTest : KudosViewModelTestBase() {
    private fun KudosViewModel.detail() = state.value.kudoDetail

    @Test
    fun `a 401 with a confirmed rejection is SessionRejected, no popup, and other actions wait for the dialog`() =
        runTest(dispatcher) {
            auth.validationOutcome = AuthSessionState.Rejected(EMAIL)
            val vm = kudoDetailOpenedViewModel()
            kudos.kudoDetail.complete(LoadResult.Unauthorized)
            settle()

            assertEquals(BlockState.SessionRejected<KudoDetailLookup>(null), vm.detail())
            assertFalse(vm.state.value.showKudoDetailErrorPopup)
            assertTrue(vm.state.value.isSessionRejected)
            assertEquals(1, auth.validateCalls)
            val before = vm.state.value
            vm.onKudoDetailPullToRefresh()
            vm.onKudoDetailErrorRetry()
            vm.onKudoDetailErrorClose()
            assertFalse(vm.onKudoDetailOpened("kudos-2")) // refused: the shell must not show a detail for it
            vm.onPullToRefresh()
            settle()
            assertEquals(before, vm.state.value)
            assertEquals(1, kudos.kudoDetail.calls)
        }

    @Test
    fun `a rejected card keeps what was on screen behind the F001 dialog`() = runTest(dispatcher) {
        auth.validationOutcome = AuthSessionState.Rejected(EMAIL)
        val vm = kudoDetailLoadedViewModel()
        vm.onKudoDetailPullToRefresh()
        settle()
        kudos.kudoDetail.complete(LoadResult.Unauthorized)
        settle()

        assertEquals(BlockState.SessionRejected(KudoDetailLookup.Found(sampleKudoDetail())), vm.detail())
        assertFalse(vm.state.value.showKudoDetailErrorPopup)
    }

    @Test
    fun `a 401 while the session stays valid is an ordinary failure`() = runTest(dispatcher) {
        auth.validationOutcome = null
        val vm = kudoDetailOpenedViewModel()
        kudos.kudoDetail.complete(LoadResult.Unauthorized)
        settle()

        assertEquals(BlockState.Failed<KudoDetailLookup>(null), vm.detail())
        assertTrue(vm.state.value.showKudoDetailErrorPopup)
        assertEquals(1, auth.validateCalls)
    }

    @Test
    fun `a session that is not ready fails the read without sending it`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Boolean>()
        auth.readyGate = gate
        val vm = kudoDetailOpenedViewModel()
        gate.complete(false)
        settle()

        assertEquals(0, kudos.kudoDetail.calls)
        assertEquals(BlockState.Failed<KudoDetailLookup>(null), vm.detail())
        assertTrue(vm.state.value.showKudoDetailErrorPopup)
    }

    @Test
    fun `opening while signed out sends nothing`() = runTest(dispatcher) {
        auth.sessionState.value = AuthSessionState.SignedOut
        val vm = newViewModel()

        assertFalse(vm.onKudoDetailOpened(DETAIL_ID)) // refused: the shell must not show a detail for it
        settle()

        assertEquals(0, kudos.kudoDetail.calls)
        assertEquals(KudosState(), vm.state.value)
    }

    @Test
    fun `an accepted open says so, so the shell may show the detail`() = runTest(dispatcher) {
        val vm = newViewModel()

        assertTrue(vm.onKudoDetailOpened(DETAIL_ID))
        settle()

        assertEquals(1, kudos.kudoDetail.calls)
    }

    @Test
    fun `sign-out cancels the read and the next session starts from nothing`() = runTest(dispatcher) {
        val vm = kudoDetailOpenedViewModel()
        assertEquals(1, kudos.kudoDetail.inFlight)

        auth.sessionState.value = AuthSessionState.SignedOut
        settle()

        assertEquals(KudosState(), vm.state.value)
        assertEquals(0, kudos.kudoDetail.inFlight)

        vm.onKudoDetailPullToRefresh() // no Kudos to reload after a reset
        settle()
        assertEquals(1, kudos.kudoDetail.calls)
    }

    @Test
    fun `sign-out drops a loaded Kudos`() = runTest(dispatcher) {
        val vm = kudoDetailLoadedViewModel()

        auth.sessionState.value = AuthSessionState.SignedOut
        settle()

        assertEquals(KudosState(), vm.state.value)
    }
}
