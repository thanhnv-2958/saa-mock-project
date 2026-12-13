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
 * F005 SM-003 and ALG-004 through the ViewModel (A20): pages append after the last card, the tail is idle, loading or
 * at the end, a failed page is one toast event and no retry row, and a late page never lands after reopen or pull.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class KudosViewModelAllKudosMoreTest : KudosViewModelTestBase() {
    private fun KudosViewModel.cards() = (state.value.allKudosList as BlockState.Loaded).data

    @Test
    fun `25 rows arrive as 10, 10 and 5, in order, unique, each page after the last card`() = runTest(dispatcher) {
        val all = allKudosRows(0, 25)
        val vm = allKudosLoadedViewModel(all.take(10))

        vm.onAllKudosLoadMore()
        settle()
        assertEquals(AllKudosTail.LoadingMore, vm.state.value.allKudosTail)
        assertEquals(all.take(10), vm.cards())
        kudos.allKudosPages.complete(LoadResult.Success(all.subList(10, 20)))
        settle()
        assertEquals(AllKudosTail.Idle, vm.state.value.allKudosTail)

        vm.onAllKudosLoadMore()
        settle()
        kudos.allKudosPages.complete(LoadResult.Success(all.subList(20, 25)))
        settle()

        assertEquals(all, vm.cards())
        assertEquals(all.map { it.id }.toSet().size, vm.cards().size)
        assertEquals(AllKudosTail.End, vm.state.value.allKudosTail)
        assertEquals(
            listOf(null, AllKudosPaging.cursor(all.take(10)), AllKudosPaging.cursor(all.take(20))),
            kudos.allKudosPageCursors,
        )
    }

    @Test
    fun `a repeated id is not appended twice, and the tail still follows the original page size`() = runTest(dispatcher) {
        val all = allKudosRows(0, 13)
        val vm = allKudosLoadedViewModel(all.take(10))
        vm.onAllKudosLoadMore()
        settle()
        kudos.allKudosPages.complete(LoadResult.Success(all.subList(8, 10) + all.subList(10, 13))) // 5 rows, 2 repeats
        settle()

        assertEquals(all, vm.cards())
        assertEquals(AllKudosTail.End, vm.state.value.allKudosTail)
    }

    @Test
    fun `a page that ends exactly on 10 asks once more and an empty answer ends the list`() = runTest(dispatcher) {
        val all = allKudosRows(0, 20)
        val vm = allKudosLoadedViewModel(all.take(10))
        vm.onAllKudosLoadMore()
        settle()
        kudos.allKudosPages.complete(LoadResult.Success(all.drop(10)))
        settle()
        assertEquals(AllKudosTail.Idle, vm.state.value.allKudosTail)

        vm.onAllKudosLoadMore()
        settle()
        kudos.allKudosPages.complete(LoadResult.Success(emptyList()))
        settle()

        assertEquals(all, vm.cards())
        assertEquals(AllKudosTail.End, vm.state.value.allKudosTail)
    }

    @Test
    fun `load more is ignored while loading, at the end, refreshing or before the list is loaded`() = runTest(dispatcher) {
        val unopened = newViewModel()
        unopened.onAllKudosLoadMore()
        val loading = allKudosOpenedViewModel()
        loading.onAllKudosLoadMore()
        settle()
        assertEquals(1, kudos.allKudosPages.calls) // only the first page of `loading`
        kudos.allKudosPages.complete(LoadResult.Success(allKudosRows(0, 3))) // an End list
        settle()
        loading.onAllKudosLoadMore()
        settle()
        assertEquals(1, kudos.allKudosPages.calls)

        val vm = allKudosLoadedViewModel()
        vm.onAllKudosLoadMore()
        vm.onAllKudosLoadMore() // second call while LoadingMore
        settle()
        assertEquals(1, kudos.allKudosPageCursors.count { it != null })
        kudos.allKudosPages.complete(LoadResult.Success(allKudosRows(10, 10)))
        settle()
        vm.onAllKudosPullToRefresh() // refreshing: no load more
        vm.onAllKudosLoadMore()
        settle()
        assertEquals(1, kudos.allKudosPageCursors.count { it != null })
        assertEquals(AllKudosTail.Idle, vm.state.value.allKudosTail)
    }

    @Test
    fun `a failed page is one event, the tail idles, the cards stay, no popup, and the next call asks the same page`() =
        runTest(dispatcher) {
            val first = allKudosRows(0, 10)
            val vm = allKudosLoadedViewModel(first)
            val events = collectEvents(vm)

            vm.onAllKudosLoadMore()
            settle()
            kudos.allKudosPages.complete(LoadResult.Failure)
            settle()

            assertEquals(listOf(KudosEvent.AllKudosPageFailed), events)
            assertEquals(AllKudosTail.Idle, vm.state.value.allKudosTail)
            assertEquals(first, vm.cards())
            assertFalse(vm.state.value.showAllKudosErrorPopup)
            assertFalse(vm.state.value.showErrorPopup)

            vm.onAllKudosLoadMore()
            settle()
            assertEquals(AllKudosTail.LoadingMore, vm.state.value.allKudosTail)
            assertEquals(2, kudos.allKudosPageCursors.count { it == AllKudosPaging.cursor(first) })
            kudos.allKudosPages.complete(LoadResult.Success(allKudosRows(10, 10)))
            settle()
            assertEquals(20, vm.cards().size)
            assertEquals(1, events.size)
        }

    @Test
    fun `pull cancels a page in flight so it never appends and never raises the event`() = runTest(dispatcher) {
        val vm = allKudosLoadedViewModel(allKudosRows(0, 10))
        val events = collectEvents(vm)
        vm.onAllKudosLoadMore()
        settle()

        vm.onAllKudosPullToRefresh()
        settle()
        assertEquals(AllKudosTail.Idle, vm.state.value.allKudosTail)
        assertEquals(1, kudos.allKudosPages.inFlight) // only the reload
        val fresh = allKudosRows(200, 10)
        kudos.allKudosPages.complete(LoadResult.Success(fresh))
        settle()

        assertEquals(fresh, vm.cards())
        assertTrue(events.isEmpty())
    }

    @Test
    fun `reopening cancels a page in flight so a late failure or page changes nothing`() = runTest(dispatcher) {
        val vm = allKudosLoadedViewModel(allKudosRows(0, 10))
        val events = collectEvents(vm)
        vm.onAllKudosLoadMore()
        settle()

        vm.onAllKudosOpened()
        settle()
        assertEquals(BlockState.Loading, vm.state.value.allKudosList)
        assertEquals(1, kudos.allKudosPages.inFlight)
        val fresh = allKudosRows(300, 10)
        kudos.allKudosPages.complete(LoadResult.Success(fresh))
        settle()

        assertEquals(fresh, vm.cards())
        assertEquals(AllKudosTail.Idle, vm.state.value.allKudosTail)
        assertTrue(events.isEmpty())
    }

    @Test
    fun `closing All Kudos drops a page in flight, so no toast follows the user out and none waits for the next open`() =
        runTest(dispatcher) {
            val first = allKudosRows(0, 10)
            val vm = allKudosLoadedViewModel(first)
            val events = collectEvents(vm)
            vm.onAllKudosLoadMore()
            settle()

            vm.onAllKudosClosed()
            settle()

            assertEquals(0, kudos.allKudosPages.inFlight)
            assertEquals(AllKudosTail.Idle, vm.state.value.allKudosTail)
            assertEquals(first, vm.cards())
            vm.onAllKudosOpened()
            settle()
            kudos.allKudosPages.complete(LoadResult.Success(allKudosRows(0, 10)))
            settle()
            assertTrue(events.isEmpty())
        }

    @Test
    fun `closing All Kudos keeps the end of the list, so a detail visit and back asks for no further page`() =
        runTest(dispatcher) {
            val all = allKudosRows(0, 13)
            val vm = allKudosLoadedViewModel(all.take(10))
            vm.onAllKudosLoadMore()
            settle()
            kudos.allKudosPages.complete(LoadResult.Success(all.drop(10)))
            settle()
            assertEquals(AllKudosTail.End, vm.state.value.allKudosTail)
            val pagesSent = kudos.allKudosPageCursors.size

            vm.onAllKudosClosed()
            vm.onAllKudosLoadMore()
            settle()

            assertEquals(AllKudosTail.End, vm.state.value.allKudosTail)
            assertEquals(pagesSent, kudos.allKudosPageCursors.size)
            assertEquals(0, kudos.allKudosPages.inFlight)
        }
}
