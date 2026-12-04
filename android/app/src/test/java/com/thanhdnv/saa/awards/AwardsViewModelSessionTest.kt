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

/**
 * F004 FR-602 / F001 DEC-011: a 401 asks the session check and only a confirmed rejection goes to the F001 dialog.
 * F001 BR-005: data and selection live for the session and reset on `SignedOut`, not while the dialog shows.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class AwardsViewModelSessionTest : AwardsViewModelTestBase() {
    private val rejected = AuthSessionState.Rejected(EMAIL)

    @Test
    fun `401 with a confirmed rejection marks SessionRejected and shows no popup`() = runTest(dispatcher) {
        auth.validationOutcome = rejected
        val vm = openedViewModel()

        awards.loads.complete(LoadResult.Unauthorized)
        settle()

        assertEquals(BlockState.SessionRejected<List<AwardRecord>>(null), vm.state.value.awards)
        assertFalse(vm.state.value.showErrorPopup)
        assertEquals(1, auth.validateCalls)
    }

    @Test
    fun `401 while the session stays valid is an ordinary failure, and Retry works`() = runTest(dispatcher) {
        auth.validationOutcome = null // the token was only stale, or the check was offline: session unchanged
        val vm = openedViewModel()

        awards.loads.complete(LoadResult.Unauthorized)
        settle()
        assertEquals(BlockState.Failed<List<AwardRecord>>(null), vm.state.value.awards)
        assertTrue(vm.state.value.showErrorPopup)
        assertEquals(1, auth.validateCalls)

        vm.onErrorRetry()
        settle()
        awards.loads.complete(LoadResult.Success(sampleAwards))
        settle()
        assertEquals(BlockState.Loaded(sampleAwards), vm.state.value.awards)
        assertEquals(1, auth.validateCalls)
    }

    @Test
    fun `401 during a refresh keeps the data, with no popup once the rejection is confirmed`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        auth.validationOutcome = rejected
        vm.onPullToRefresh()
        settle()

        awards.loads.complete(LoadResult.Unauthorized)
        settle()

        assertEquals(BlockState.SessionRejected(sampleAwards), vm.state.value.awards)
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `401 during a refresh without a confirmed rejection keeps the data behind the popup`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onPullToRefresh()
        settle()

        awards.loads.complete(LoadResult.Unauthorized)
        settle()

        assertEquals(BlockState.Failed(sampleAwards), vm.state.value.awards)
        assertTrue(vm.state.value.showErrorPopup)
        assertEquals(1, auth.validateCalls)
    }

    @Test
    fun `401 after another screen already saw the rejection does not ask the server again`() = runTest(dispatcher) {
        val vm = openedViewModel()
        auth.sessionState.value = rejected // Home's own 401, or the foreground check, got there first
        settle()

        awards.loads.complete(LoadResult.Unauthorized)
        settle()

        assertEquals(BlockState.SessionRejected<List<AwardRecord>>(null), vm.state.value.awards)
        assertEquals(0, auth.validateCalls)
    }

    @Test
    fun `pull, Retry and Close do nothing while the session is rejected`() = runTest(dispatcher) {
        auth.validationOutcome = rejected
        val vm = openedViewModel()
        awards.loads.complete(LoadResult.Unauthorized)
        settle()

        vm.onPullToRefresh()
        vm.onErrorRetry()
        vm.onErrorClose()
        settle()

        assertEquals(1, awards.loads.calls)
        assertEquals(BlockState.SessionRejected<List<AwardRecord>>(null), vm.state.value.awards)
    }

    @Test
    fun `a rejected session keeps data and selection until OK on the dialog ends the session`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onAwardSelected(SECOND_ID)
        auth.sessionState.value = rejected
        settle()
        val selected = AwardsSelection(SECOND_ID, AwardsScrollTarget.ImageBlock)
        assertEquals(AwardsState(BlockState.Loaded(sampleAwards), selected), vm.state.value)

        auth.sessionState.value = AuthSessionState.SignedOut
        settle()

        assertEquals(AwardsState(BlockState.Idle, AwardsSelection()), vm.state.value)
    }

    @Test
    fun `sign-out resets data and selection and cancels the request in flight`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onAwardSelected(SECOND_ID)
        vm.onPullToRefresh()
        settle()
        assertEquals(1, awards.loads.inFlight)

        auth.sessionState.value = AuthSessionState.SignedOut
        settle()

        assertEquals(AwardsState(BlockState.Idle, AwardsSelection()), vm.state.value)
        assertEquals(0, awards.loads.inFlight)
    }

    @Test
    fun `sign-out while the session check runs drops the result`() = runTest(dispatcher) {
        val vm = openedViewModel()
        awards.loads.complete(LoadResult.Unauthorized)
        auth.sessionState.value = AuthSessionState.SignedOut
        settle()

        assertEquals(AwardsState(BlockState.Idle, AwardsSelection()), vm.state.value)
    }

    @Test
    fun `the next session loads again on its first open, not on sign-in`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        auth.sessionState.value = AuthSessionState.SignedOut
        settle()

        auth.sessionState.value = AuthSessionState.SignedIn(EMAIL)
        settle()
        assertEquals(1, awards.loads.calls)
        assertEquals(BlockState.Idle, vm.state.value.awards)

        vm.onOpened()
        settle()
        assertEquals(2, awards.loads.calls)
        assertEquals(BlockState.Loading, vm.state.value.awards)

        awards.loads.complete(LoadResult.Success(refreshedAwards))
        settle()
        assertEquals(AwardsState(BlockState.Loaded(refreshedAwards), AwardsSelection()), vm.state.value)
    }
}
