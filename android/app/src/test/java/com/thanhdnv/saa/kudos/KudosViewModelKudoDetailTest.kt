package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.home.BlockState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * F005 SM-004 (A24, BR-014): the detail is its own block, loaded by id on every open, with its own popup, pull-to-refresh
 * and not-found state. The tab's blocks, popup and the All Kudos list never take part.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class KudosViewModelKudoDetailTest : KudosViewModelTestBase() {
    private fun KudosViewModel.detail() = state.value.kudoDetail
    private val found = KudoDetailLookup.Found(sampleKudoDetail())

    @Test
    fun `nothing is requested before the detail is opened, not even by the tab`() = runTest(dispatcher) {
        val vm = loadedViewModel()

        assertEquals(0, kudos.kudoDetail.calls)
        assertEquals(BlockState.Idle, vm.detail())
        assertFalse(vm.state.value.showKudoDetailErrorPopup)
    }

    @Test
    fun `open shows the spinner, requests that id, then the Kudos with its images`() = runTest(dispatcher) {
        val vm = kudoDetailOpenedViewModel("kudos-9")

        assertEquals(BlockState.Loading, vm.detail())
        assertEquals(listOf("kudos-9"), kudos.kudoDetailIds)

        val detail = sampleKudoDetail(sampleKudosRecord(id = "kudos-9"), imageCount = 3)
        kudos.kudoDetail.complete(LoadResult.Success(detail))
        settle()

        assertEquals(BlockState.Loaded(KudoDetailLookup.Found(detail)), vm.detail())
        assertFalse(vm.state.value.showKudoDetailErrorPopup)
    }

    @Test
    fun `a Kudos that no longer exists is the not-found state, with no popup`() = runTest(dispatcher) {
        val vm = kudoDetailOpenedViewModel()
        kudos.kudoDetail.complete(LoadResult.Success(null))
        settle()

        assertEquals(BlockState.Loaded(KudoDetailLookup.NotFound), vm.detail())
        assertFalse(vm.state.value.showKudoDetailErrorPopup)
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `a failed read opens the detail's own popup and not the tab's nor All Kudos'`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onKudoDetailOpened(DETAIL_ID)
        settle()
        kudos.kudoDetail.complete(LoadResult.Failure)
        settle()

        assertEquals(BlockState.Failed<KudoDetailLookup>(null), vm.detail())
        assertTrue(vm.state.value.showKudoDetailErrorPopup)
        assertFalse(vm.state.value.showErrorPopup)
        assertFalse(vm.state.value.showAllKudosErrorPopup)
    }

    @Test
    fun `a failed tab block does not open the detail popup`() = runTest(dispatcher) {
        val vm = openedViewModel()
        kudos.highlight.complete(LoadResult.Failure)
        kudos.allKudos.complete(LoadResult.Success(newestCards))
        kudos.spotlight.complete(LoadResult.Success(sampleSpotlight))
        kudos.stats.complete(LoadResult.Success(sampleKudosStats))
        kudos.filterOptions.complete(LoadResult.Success(sampleFilterOptions))
        settle()

        assertTrue(vm.state.value.showErrorPopup)
        assertFalse(vm.state.value.showKudoDetailErrorPopup)
    }

    @Test
    fun `Close without data leaves the hint, Retry reloads and a pull from the hint loads again`() = runTest(dispatcher) {
        val vm = kudoDetailOpenedViewModel()
        kudos.kudoDetail.complete(LoadResult.Failure)
        settle()

        vm.onKudoDetailErrorClose()
        assertEquals(BlockState.Dismissed, vm.detail())
        assertFalse(vm.state.value.showKudoDetailErrorPopup)

        vm.onKudoDetailPullToRefresh()
        settle()
        assertEquals(BlockState.Loading, vm.detail())
        kudos.kudoDetail.complete(LoadResult.Failure)
        settle()

        vm.onKudoDetailErrorRetry()
        settle()
        assertEquals(BlockState.Loading, vm.detail())
        assertEquals(listOf(DETAIL_ID, DETAIL_ID, DETAIL_ID), kudos.kudoDetailIds)
        kudos.kudoDetail.complete(LoadResult.Success(sampleKudoDetail()))
        settle()
        assertEquals(BlockState.Loaded(found), vm.detail())
    }

    @Test
    fun `a pull from the not-found state shows the spinner and loads again`() = runTest(dispatcher) {
        val vm = kudoDetailOpenedViewModel()
        kudos.kudoDetail.complete(LoadResult.Success(null))
        settle()

        vm.onKudoDetailPullToRefresh()
        settle()

        assertEquals(BlockState.Loading, vm.detail())
        kudos.kudoDetail.complete(LoadResult.Success(sampleKudoDetail()))
        settle()
        assertEquals(BlockState.Loaded(found), vm.detail())
    }

    @Test
    fun `a pull on the card reloads behind it, a failure keeps it and Close shows it again`() = runTest(dispatcher) {
        val vm = kudoDetailLoadedViewModel()

        vm.onKudoDetailPullToRefresh()
        settle()
        assertEquals(BlockState.Loaded(found, refreshing = true), vm.detail())

        kudos.kudoDetail.complete(LoadResult.Failure)
        settle()
        assertEquals(BlockState.Failed<KudoDetailLookup>(found), vm.detail())
        assertTrue(vm.state.value.showKudoDetailErrorPopup)

        vm.onKudoDetailErrorClose()
        assertEquals(BlockState.Loaded(found), vm.detail())
        assertFalse(vm.state.value.showKudoDetailErrorPopup)
    }

    @Test
    fun `a pull that succeeds replaces the card`() = runTest(dispatcher) {
        val vm = kudoDetailLoadedViewModel()
        vm.onKudoDetailPullToRefresh()
        settle()

        val newer = sampleKudoDetail(sampleKudosRecord(heartsCount = 9), imageCount = 0)
        kudos.kudoDetail.complete(LoadResult.Success(newer))
        settle()

        assertEquals(BlockState.Loaded(KudoDetailLookup.Found(newer)), vm.detail())
    }

    @Test
    fun `a pull from the popup's own Retry keeps the card behind the reload`() = runTest(dispatcher) {
        val vm = kudoDetailLoadedViewModel()
        vm.onKudoDetailPullToRefresh()
        settle()
        kudos.kudoDetail.complete(LoadResult.Failure)
        settle()

        vm.onKudoDetailErrorRetry()
        settle()

        assertEquals(BlockState.Loaded(found, refreshing = true), vm.detail())
    }

    @Test
    fun `every open drops the old Kudos, and a request still in flight never lands`() = runTest(dispatcher) {
        val vm = kudoDetailLoadedViewModel()

        vm.onKudoDetailOpened("kudos-2") // another Kudos: the first one's card must be gone at once (BR-014)
        settle()
        assertEquals(BlockState.Loading, vm.detail())

        vm.onKudoDetailOpened("kudos-3") // a second tap before the first answered: that request is cancelled
        settle()
        assertEquals(1, kudos.kudoDetail.inFlight)
        val fresh = sampleKudoDetail(sampleKudosRecord(id = "kudos-3"))
        kudos.kudoDetail.complete(LoadResult.Success(fresh))
        settle()

        assertEquals(BlockState.Loaded(KudoDetailLookup.Found(fresh)), vm.detail())
        assertEquals(listOf("kudos-1", "kudos-2", "kudos-3"), kudos.kudoDetailIds)
    }

    @Test
    fun `reopening the same Kudos loads it again instead of showing the old card`() = runTest(dispatcher) {
        val vm = kudoDetailLoadedViewModel()

        vm.onKudoDetailOpened(DETAIL_ID)
        settle()

        assertEquals(BlockState.Loading, vm.detail())
        assertEquals(2, kudos.kudoDetail.calls)
    }

    @Test
    fun `a pull and a retry load the Kudos that was opened last`() = runTest(dispatcher) {
        val vm = kudoDetailOpenedViewModel("kudos-7")
        kudos.kudoDetail.complete(LoadResult.Failure)
        settle()
        vm.onKudoDetailErrorRetry()
        settle()
        kudos.kudoDetail.complete(LoadResult.Success(sampleKudoDetail(sampleKudosRecord(id = "kudos-7"))))
        settle()
        vm.onKudoDetailPullToRefresh()
        settle()

        assertEquals(listOf("kudos-7", "kudos-7", "kudos-7"), kudos.kudoDetailIds)
    }

    @Test
    fun `the detail does not touch the tab's blocks, filter or All Kudos list`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        val before = vm.state.value

        vm.onKudoDetailOpened(DETAIL_ID)
        settle()
        kudos.kudoDetail.complete(LoadResult.Success(sampleKudoDetail()))
        settle()

        assertEquals(before.copy(kudoDetail = vm.detail(), hearts = vm.state.value.hearts), vm.state.value)
        assertEquals(0, kudos.allKudosPages.calls)
        assertFalse(vm.state.value.isRefreshing)
    }
}
