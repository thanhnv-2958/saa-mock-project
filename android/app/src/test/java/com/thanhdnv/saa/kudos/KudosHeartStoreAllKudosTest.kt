package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.content.LoadResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** F006 BR-009 / F005 FR-277: a heart on All Kudos writes the one entry per Kudos id that Highlight and the 3 newest read. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class KudosHeartStoreAllKudosTest : KudosViewModelTestBase() {
    @Test
    fun `a heart on a card only in All Kudos goes pending, writes, re-reads and updates its entry`() = runTest(dispatcher) {
        val vm = allKudosLoadedViewModel(allKudosRows(0, 10).map { it.copy(heartsCount = 2) })

        vm.onHeartTap("all-4")
        assertEquals(HeartEntry(2, hearted = false, pending = true), vm.state.value.hearts["all-4"])
        settle()
        hearts.adds.complete(HeartWriteResult.Done)
        settle()
        kudos.oneKudos.complete(LoadResult.Success(allKudosRows(4, 1)[0].copy(heartsCount = 3, heartedByMe = true)))
        settle()

        assertEquals(HeartEntry(3, hearted = true, pending = false), vm.state.value.hearts["all-4"])
        assertEquals(listOf("all-4"), hearts.adds.kudosIds)
        assertEquals(listOf("all-4"), kudos.reReadIds)
    }

    @Test
    fun `a heart tapped on All Kudos shows at once on the same Kudos in the tab's lists`() = runTest(dispatcher) {
        val vm = loadedViewModel() // kudos-3 is in Highlight and in the 3 newest
        vm.onAllKudosOpened()
        settle()
        kudos.allKudosPages.complete(LoadResult.Success(listOf(sampleKudosRecord("kudos-3", heartsCount = 1)) + allKudosRows(0, 9)))
        settle()

        vm.onHeartTap("kudos-3")
        settle()
        hearts.adds.complete(HeartWriteResult.Done)
        settle()
        kudos.oneKudos.complete(LoadResult.Success(newestCards[0].copy(heartsCount = 2, heartedByMe = true)))
        settle()

        assertEquals(HeartEntry(2, hearted = true, pending = false), vm.state.value.hearts["kudos-3"])
        assertEquals(1, hearts.adds.kudosIds.size) // one entry, one write, whichever list the heart was tapped on
    }

    @Test
    fun `my own Kudos on All Kudos sends nothing`() = runTest(dispatcher) {
        val rows = allKudosRows(0, 10).mapIndexed { i, r -> if (i == 2) r.copy(sentByMe = true) else r }
        val vm = allKudosLoadedViewModel(rows)
        val before = vm.state.value

        vm.onHeartTap("all-2")
        settle()

        assertTrue(hearts.adds.kudosIds.isEmpty() && hearts.removes.kudosIds.isEmpty())
        assertEquals(before, vm.state.value)
    }

    @Test
    fun `a card that arrives on a later page can be hearted and a failed write restores it`() = runTest(dispatcher) {
        val vm = allKudosLoadedViewModel()
        val events = collectEvents(vm)
        vm.onAllKudosLoadMore()
        settle()
        kudos.allKudosPages.complete(LoadResult.Success(allKudosRows(10, 3).map { it.copy(heartsCount = 7) }))
        settle()
        assertEquals(HeartEntry(7, hearted = false, pending = false), vm.state.value.hearts["all-11"])

        vm.onHeartTap("all-11")
        settle()
        hearts.adds.complete(HeartWriteResult.Failure)
        settle()

        assertEquals(HeartEntry(7, hearted = false, pending = false), vm.state.value.hearts["all-11"])
        assertEquals(listOf(KudosEvent.HeartFailed), events)
    }

    @Test
    fun `a reload of the list keeps a heart that is still pending`() = runTest(dispatcher) {
        val vm = allKudosLoadedViewModel()
        vm.onHeartTap("all-1")
        settle()
        assertEquals(true, vm.state.value.hearts["all-1"]?.pending)

        vm.onAllKudosPullToRefresh()
        settle()
        kudos.allKudosPages.complete(LoadResult.Success(allKudosRows(0, 10).map { it.copy(heartsCount = 9) }))
        settle()

        assertEquals(HeartEntry(3, hearted = false, pending = true), vm.state.value.hearts["all-1"])
        assertEquals(HeartEntry(9, hearted = false, pending = false), vm.state.value.hearts["all-2"])
    }
}
