package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.content.LoadResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** F006 BR-009 / F005 FR-286: the detail's heart is the one entry per Kudos id that Highlight, the 3 newest and All Kudos read. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class KudosHeartStoreKudoDetailTest : KudosViewModelTestBase() {
    @Test
    fun `a heart on the detail goes pending, writes, re-reads and updates its entry`() = runTest(dispatcher) {
        val vm = kudoDetailLoadedViewModel(sampleKudoDetail(sampleKudosRecord(heartsCount = 4)))
        assertEquals(HeartEntry(4, hearted = false, pending = false), vm.state.value.hearts[DETAIL_ID])

        vm.onHeartTap(DETAIL_ID)
        assertEquals(HeartEntry(4, hearted = false, pending = true), vm.state.value.hearts[DETAIL_ID])
        settle()
        hearts.adds.complete(HeartWriteResult.Done)
        settle()
        kudos.oneKudos.complete(LoadResult.Success(sampleKudosRecord(heartsCount = 5, heartedByMe = true)))
        settle()

        assertEquals(HeartEntry(5, hearted = true, pending = false), vm.state.value.hearts[DETAIL_ID])
        assertEquals(listOf(DETAIL_ID), hearts.adds.kudosIds)
        assertEquals(listOf(DETAIL_ID), kudos.reReadIds)
    }

    @Test
    fun `a heart tapped on the detail shows at once on the same Kudos in the tab's lists and All Kudos`() = runTest(dispatcher) {
        val vm = loadedViewModel() // kudos-1 is in Highlight
        vm.onAllKudosOpened()
        settle()
        kudos.allKudosPages.complete(LoadResult.Success(listOf(sampleKudosRecord("kudos-1", heartsCount = 5)) + allKudosRows(0, 9)))
        settle()
        vm.onKudoDetailOpened("kudos-1")
        settle()
        kudos.kudoDetail.complete(LoadResult.Success(sampleKudoDetail(sampleKudosRecord("kudos-1", heartsCount = 5))))
        settle()

        vm.onHeartTap("kudos-1")
        settle()
        hearts.adds.complete(HeartWriteResult.Done)
        settle()
        kudos.oneKudos.complete(LoadResult.Success(sampleKudosRecord("kudos-1", heartsCount = 6, heartedByMe = true)))
        settle()

        // One entry per id: Highlight, All Kudos and the detail all read it.
        assertEquals(HeartEntry(6, hearted = true, pending = false), vm.state.value.hearts["kudos-1"])
        assertEquals(1, hearts.adds.kudosIds.size)
    }

    @Test
    fun `a heart tapped on a card shows on the detail opened afterwards, until its own load answers`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onHeartTap("kudos-1")
        settle()
        assertEquals(HeartEntry(5, hearted = false, pending = true), vm.state.value.hearts["kudos-1"])

        vm.onKudoDetailOpened("kudos-1")
        settle()
        kudos.kudoDetail.complete(LoadResult.Success(sampleKudoDetail(sampleKudosRecord("kudos-1", heartsCount = 5))))
        settle()

        // The detail load does not overwrite the pending write (withServerValues).
        assertEquals(HeartEntry(5, hearted = false, pending = true), vm.state.value.hearts["kudos-1"])
        assertEquals(1, hearts.adds.kudosIds.size)
    }

    @Test
    fun `a detail load that left before a write settled does not undo it`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onKudoDetailOpened("kudos-1") // the read leaves now, carrying the stamp from before the write
        settle()
        vm.onHeartTap("kudos-1")
        settle()
        hearts.adds.complete(HeartWriteResult.Done)
        settle()
        kudos.oneKudos.complete(LoadResult.Success(sampleKudosRecord("kudos-1", heartsCount = 6, heartedByMe = true)))
        settle()
        kudos.kudoDetail.complete(LoadResult.Success(sampleKudoDetail(sampleKudosRecord("kudos-1", heartsCount = 5))))
        settle()

        assertEquals(HeartEntry(6, hearted = true, pending = false), vm.state.value.hearts["kudos-1"])
    }

    @Test
    fun `a pull on the detail brings the server's heart values`() = runTest(dispatcher) {
        val vm = kudoDetailLoadedViewModel(sampleKudoDetail(sampleKudosRecord(heartsCount = 4)))
        vm.onKudoDetailPullToRefresh()
        settle()
        kudos.kudoDetail.complete(LoadResult.Success(sampleKudoDetail(sampleKudosRecord(heartsCount = 7, heartedByMe = true))))
        settle()

        assertEquals(HeartEntry(7, hearted = true, pending = false), vm.state.value.hearts[DETAIL_ID])
    }

    @Test
    fun `my own Kudos, anonymous or not, cannot be hearted on the detail`() = runTest(dispatcher) {
        val own = sampleAnonymousKudosRecord(id = "kudos-5", sentByMe = true)
        val vm = kudoDetailLoadedViewModel(sampleKudoDetail(own))
        val before = vm.state.value

        vm.onHeartTap("kudos-5")
        settle()

        assertTrue(hearts.adds.kudosIds.isEmpty() && hearts.removes.kudosIds.isEmpty())
        assertEquals(before, vm.state.value)
    }

    @Test
    fun `an anonymous Kudos from someone else can be hearted`() = runTest(dispatcher) {
        val vm = kudoDetailLoadedViewModel(sampleKudoDetail(sampleAnonymousKudosRecord(id = "kudos-6")))

        vm.onHeartTap("kudos-6")
        settle()

        assertEquals(listOf("kudos-6"), hearts.adds.kudosIds)
    }

    @Test
    fun `a not-found Kudos has nothing to heart`() = runTest(dispatcher) {
        val vm = kudoDetailOpenedViewModel()
        kudos.kudoDetail.complete(LoadResult.Success(null))
        settle()

        vm.onHeartTap(DETAIL_ID)
        settle()

        assertTrue(hearts.adds.kudosIds.isEmpty())
    }
}
