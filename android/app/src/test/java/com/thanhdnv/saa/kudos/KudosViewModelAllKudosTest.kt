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
 * F005 SM-001 on the first page of All Kudos (A19): a sixth block outside the tab's five, with its own popup, hint,
 * pull-to-refresh and reload on every open (BR-013). The tab's blocks, popup and filter never take part (BR-012).
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class KudosViewModelAllKudosTest : KudosViewModelTestBase() {
    private fun KudosViewModel.list() = state.value.allKudosList

    @Test
    fun `nothing is requested before All Kudos is opened, not even by the tab`() = runTest(dispatcher) {
        val vm = loadedViewModel()

        assertEquals(0, kudos.allKudosPages.calls)
        assertEquals(BlockState.Idle, vm.list())
        assertEquals(AllKudosTail.Idle, vm.state.value.allKudosTail)
    }

    @Test
    fun `open shows the spinner, then the first page unfiltered`() = runTest(dispatcher) {
        val vm = allKudosOpenedViewModel()

        assertEquals(BlockState.Loading, vm.list())
        assertEquals(listOf<KudosPageCursor?>(null), kudos.allKudosPageCursors)

        val page = allKudosRows(0, 10)
        kudos.allKudosPages.complete(LoadResult.Success(page))
        settle()

        assertEquals(BlockState.Loaded(page), vm.list())
        assertEquals(AllKudosTail.Idle, vm.state.value.allKudosTail)
        assertFalse(vm.state.value.showAllKudosErrorPopup)
    }

    @Test
    fun `a first page shorter than 10 is the whole list, an empty one is not an error`() = runTest(dispatcher) {
        val vm = allKudosLoadedViewModel(allKudosRows(0, 9))
        assertEquals(AllKudosTail.End, vm.state.value.allKudosTail)

        vm.onAllKudosOpened()
        settle()
        kudos.allKudosPages.complete(LoadResult.Success(emptyList()))
        settle()

        assertEquals(BlockState.Loaded(emptyList<KudosRecord>()), vm.list())
        assertEquals(AllKudosTail.End, vm.state.value.allKudosTail)
        assertFalse(vm.state.value.showAllKudosErrorPopup)
    }

    @Test
    fun `every open drops the old cards and a request still in flight never lands`() = runTest(dispatcher) {
        val vm = allKudosLoadedViewModel(allKudosRows(0, 10))

        vm.onAllKudosOpened()
        settle()
        assertEquals(BlockState.Loading, vm.list())
        assertEquals(AllKudosTail.Idle, vm.state.value.allKudosTail)

        vm.onAllKudosOpened() // a second tap before the first answered: the first request is cancelled
        settle()
        assertEquals(1, kudos.allKudosPages.inFlight)
        val fresh = allKudosRows(100, 10)
        kudos.allKudosPages.complete(LoadResult.Success(fresh))
        settle()

        assertEquals(BlockState.Loaded(fresh), vm.list())
        assertEquals(3, kudos.allKudosPages.calls)
        assertEquals(listOf<KudosPageCursor?>(null, null, null), kudos.allKudosPageCursors)
    }

    @Test
    fun `a failed first page opens its own popup and not the tab's`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onAllKudosOpened()
        settle()
        kudos.allKudosPages.complete(LoadResult.Failure)
        settle()

        assertEquals(BlockState.Failed<List<KudosRecord>>(null), vm.list())
        assertTrue(vm.state.value.showAllKudosErrorPopup)
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `Retry reloads the first page, Close leaves the hint and a pull loads again`() = runTest(dispatcher) {
        val vm = allKudosOpenedViewModel()
        kudos.allKudosPages.complete(LoadResult.Failure)
        settle()

        vm.onAllKudosErrorClose()
        assertEquals(BlockState.Dismissed, vm.list())
        assertFalse(vm.state.value.showAllKudosErrorPopup)
        vm.onAllKudosPullToRefresh()
        settle()
        assertEquals(BlockState.Loading, vm.list())
        kudos.allKudosPages.complete(LoadResult.Failure)
        settle()

        vm.onAllKudosErrorRetry()
        settle()
        assertEquals(BlockState.Loading, vm.list())
        assertEquals(3, kudos.allKudosPages.calls)
        val page = allKudosRows(0, 4)
        kudos.allKudosPages.complete(LoadResult.Success(page))
        settle()
        assertEquals(BlockState.Loaded(page), vm.list())
        assertEquals(AllKudosTail.End, vm.state.value.allKudosTail)
    }

    @Test
    fun `Retry does nothing unless the first page failed`() = runTest(dispatcher) {
        val vm = allKudosLoadedViewModel()

        vm.onAllKudosErrorRetry()
        settle()

        assertEquals(1, kudos.allKudosPages.calls)
    }

    @Test
    fun `pull keeps the cards behind the indicator, a failure keeps them behind the popup`() = runTest(dispatcher) {
        val first = allKudosRows(0, 10)
        val vm = allKudosLoadedViewModel(first)

        vm.onAllKudosPullToRefresh()
        settle()
        assertEquals(BlockState.Loaded(first, refreshing = true), vm.list())
        kudos.allKudosPages.complete(LoadResult.Failure)
        settle()

        assertEquals(BlockState.Failed(first), vm.list())
        assertTrue(vm.state.value.showAllKudosErrorPopup)
        vm.onAllKudosErrorClose()
        assertEquals(BlockState.Loaded(first), vm.list())

        vm.onAllKudosPullToRefresh()
        settle()
        val newer = allKudosRows(50, 7)
        kudos.allKudosPages.complete(LoadResult.Success(newer))
        settle()
        assertEquals(BlockState.Loaded(newer), vm.list())
        assertEquals(AllKudosTail.End, vm.state.value.allKudosTail)
        assertEquals(listOf<KudosPageCursor?>(null, null, null), kudos.allKudosPageCursors)
    }

    @Test
    fun `the tab's filter and blocks never reach All Kudos`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onAllKudosOpened()
        settle()
        val page = allKudosRows(0, 10)
        kudos.allKudosPages.complete(LoadResult.Success(page))
        settle()
        val tabBefore = vm.state.value.copy(allKudosList = BlockState.Idle, allKudosTail = AllKudosTail.Idle)

        vm.onHashtagSelected(HASHTAG)
        settle()
        vm.onPullToRefresh()
        settle()

        assertEquals(BlockState.Loaded(page), vm.list())
        assertEquals(1, kudos.allKudosPages.calls) // the tab's filter and pull never reload it
        assertTrue(tabBefore.filter != vm.state.value.filter) // the filter did change on the tab
        assertEquals(listOf<KudosPageCursor?>(null), kudos.allKudosPageCursors)
    }
}
