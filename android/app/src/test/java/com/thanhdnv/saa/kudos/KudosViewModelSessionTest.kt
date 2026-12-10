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
 * F005 FR-602 / F001 DEC-011: a 401 on a read asks the session check, and only a confirmed rejection hands over to the
 * F001 dialog (no popup). F001 BR-006 / SC-009: blocks, filters, page and hearts live for the session, survive a
 * rejected session until OK, and reset on `SignedOut`; the next session loads again on its first open.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class KudosViewModelSessionTest : KudosViewModelTestBase() {
    private val rejected = AuthSessionState.Rejected(EMAIL)

    @Test
    fun `401 with a confirmed rejection marks the block SessionRejected and shows no popup`() = runTest(dispatcher) {
        auth.validationOutcome = rejected
        val vm = openedViewModel()
        kudos.highlight.complete(LoadResult.Unauthorized)
        kudos.allKudos.complete(LoadResult.Success(newestCards))
        kudos.spotlight.complete(LoadResult.Failure)
        kudos.stats.complete(LoadResult.Success(sampleKudosStats))
        kudos.filterOptions.complete(LoadResult.Success(sampleFilterOptions))
        settle()

        assertEquals(BlockState.SessionRejected<List<KudosRecord>>(null), vm.state.value.highlight)
        assertFalse(vm.state.value.showErrorPopup) // never stacked on the F001 dialog, even with another block Failed
        assertEquals(1, auth.validateCalls)
    }

    @Test
    fun `401 while the session stays valid is an ordinary failure behind the popup`() = runTest(dispatcher) {
        auth.validationOutcome = null // only a stale token, or the check was offline
        val vm = openedViewModel()
        kudos.highlight.complete(LoadResult.Unauthorized)
        kudos.allKudos.complete(LoadResult.Success(newestCards))
        kudos.spotlight.complete(LoadResult.Success(sampleSpotlight))
        kudos.stats.complete(LoadResult.Success(sampleKudosStats))
        kudos.filterOptions.complete(LoadResult.Success(sampleFilterOptions))
        settle()

        assertEquals(BlockState.Failed<List<KudosRecord>>(null), vm.state.value.highlight)
        assertTrue(vm.state.value.showErrorPopup)
        assertEquals(1, auth.validateCalls)
    }

    @Test
    fun `a 401 after the rejection is known does not ask the server again`() = runTest(dispatcher) {
        auth.validationOutcome = rejected
        val vm = openedViewModel()
        kudos.highlight.complete(LoadResult.Unauthorized)
        settle()
        kudos.spotlight.complete(LoadResult.Unauthorized)
        settle()

        assertEquals(BlockState.SessionRejected<SpotlightData>(null), vm.state.value.spotlight)
        assertEquals(1, auth.validateCalls)
    }

    @Test
    fun `pull, Retry, Close and filters do nothing while the session is rejected`() = runTest(dispatcher) {
        auth.validationOutcome = rejected
        val vm = openedViewModel()
        kudos.highlight.complete(LoadResult.Unauthorized)
        kudos.allKudos.complete(LoadResult.Success(newestCards))
        kudos.spotlight.complete(LoadResult.Failure)
        kudos.stats.complete(LoadResult.Success(sampleKudosStats))
        kudos.filterOptions.complete(LoadResult.Success(sampleFilterOptions))
        settle()
        val before = vm.state.value

        vm.onPullToRefresh()
        vm.onErrorRetry()
        vm.onErrorClose()
        vm.onHashtagSelected(HASHTAG)
        settle()

        assertEquals(listOf(1, 1, 1, 1, 1), calls())
        assertEquals(before, vm.state.value)
    }

    @Test
    fun `a session not ready in time fails every block without a request`() = runTest(dispatcher) {
        auth.readyGate = CompletableDeferred(false)
        val vm = openedViewModel()

        assertEquals(listOf(0, 0, 0, 0, 0), calls())
        assertEquals(BlockState.Failed<SpotlightData>(null), vm.state.value.spotlight)
        assertEquals(BlockState.Failed<List<KudosRecord>>(null), vm.state.value.highlight)
        assertTrue(vm.state.value.showErrorPopup)
        assertEquals(0, auth.validateCalls)
    }

    @Test
    fun `a rejected session keeps everything until OK on the dialog signs out`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onHashtagSelected(HASHTAG)
        settle()
        kudos.highlight.complete(LoadResult.Success(highlightCards))
        kudos.allKudos.complete(LoadResult.Success(newestCards))
        settle()
        vm.onHighlightPageChanged(1)
        val kept = vm.state.value
        assertEquals(1, kept.highlightPage)

        auth.sessionState.value = rejected
        settle()
        assertEquals(kept, vm.state.value)

        auth.sessionState.value = AuthSessionState.SignedOut
        settle()
        assertEquals(KudosState(), vm.state.value)
    }

    @Test
    fun `sign-out resets blocks, filter, page and hearts and cancels every request`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onHighlightPageChanged(1)
        vm.onHeartTap("kudos-1")
        vm.onDepartmentSelected(DEPARTMENT)
        vm.onPullToRefresh()
        settle()
        assertEquals(1, hearts.adds.inFlight)
        assertEquals(1, kudos.highlight.inFlight)

        auth.sessionState.value = AuthSessionState.SignedOut
        settle()

        assertEquals(KudosState(), vm.state.value)
        assertEquals(0, hearts.adds.inFlight)
        val inFlight = listOf(kudos.highlight, kudos.allKudos, kudos.spotlight, kudos.stats, kudos.filterOptions)
        assertEquals(listOf(0, 0, 0, 0, 0), inFlight.map { it.inFlight })
    }

    @Test
    fun `the next session loads again on its first open, not on sign-in`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        auth.sessionState.value = AuthSessionState.SignedOut
        settle()
        auth.sessionState.value = AuthSessionState.SignedIn(EMAIL)
        settle()
        assertEquals(listOf(1, 1, 1, 1, 1), calls())

        vm.onOpened()
        settle()

        assertEquals(listOf(2, 2, 2, 2, 2), calls())
        assertEquals(KudosFilter(), kudos.highlightFilters.last())
        assertEquals(BlockState.Loading, vm.state.value.highlight)
    }
}
