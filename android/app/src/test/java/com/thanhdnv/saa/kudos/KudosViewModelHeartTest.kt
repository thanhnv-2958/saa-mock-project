package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.home.BlockState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * F006 through the ViewModel: the heart store shares the screen state with the loaders, a failed write is one
 * one-shot toast event and never a session check (FR-604), and list loads never take a pending spinner away nor undo
 * a heart that settled after their request left.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class KudosViewModelHeartTest : KudosViewModelTestBase() {
    @Test
    fun `a heart on a card in both lists updates the one entry they share`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onHeartTap("kudos-3")
        assertEquals(HeartEntry(1, hearted = false, pending = true), vm.state.value.hearts["kudos-3"])
        settle()

        hearts.adds.complete(HeartWriteResult.Done)
        settle()
        kudos.oneKudos.complete(LoadResult.Success(newestCards[0].copy(heartsCount = 2, heartedByMe = true)))
        settle()

        assertEquals(HeartEntry(2, hearted = true, pending = false), vm.state.value.hearts["kudos-3"])
        assertEquals(listOf("kudos-3"), kudos.reReadIds)
    }

    @Test
    fun `a heart on my own kudos or on a kudos in neither list does nothing`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        val before = vm.state.value

        vm.onHeartTap("kudos-4")
        vm.onHeartTap("kudos-not-on-screen")
        settle()

        assertTrue(hearts.adds.kudosIds.isEmpty() && hearts.removes.kudosIds.isEmpty())
        assertEquals(before, vm.state.value)
    }

    @Test
    fun `a failed write, 401 included, is one toast event and never a session check`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        val events = collectEvents(vm)
        val blocksBefore = vm.state.value.copy(hearts = emptyMap())

        vm.onHeartTap("kudos-1")
        settle()
        hearts.adds.complete(HeartWriteResult.Failure)
        settle()

        assertEquals(listOf(KudosEvent.HeartFailed), events)
        assertEquals(HeartEntry(5, hearted = false, pending = false), vm.state.value.hearts["kudos-1"])
        assertEquals(0, auth.validateCalls)
        assertEquals(AuthSessionState.SignedIn(EMAIL), auth.sessionState.value)
        assertEquals(blocksBefore, vm.state.value.copy(hearts = emptyMap()))
    }

    @Test
    fun `a heart error is delivered once and not replayed to a later collector`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        val first = collectEvents(vm)
        vm.onHeartTap("kudos-1")
        settle()
        hearts.adds.complete(HeartWriteResult.Failure)
        settle()
        assertEquals(listOf(KudosEvent.HeartFailed), first)

        val second = collectEvents(vm) // e.g. the route after rotation
        settle()

        assertTrue(second.isEmpty())
        assertEquals(1, first.size)
    }

    @Test
    fun `a heart error not yet shown is dropped at sign-out`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onHeartTap("kudos-1")
        settle()
        hearts.adds.complete(HeartWriteResult.Failure)
        settle()

        auth.sessionState.value = AuthSessionState.SignedOut
        settle()
        val events = collectEvents(vm)
        settle()

        assertTrue(events.isEmpty())
    }

    @Test
    fun `a refresh landing while a heart is pending keeps its spinner`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onHeartTap("kudos-1")
        vm.onPullToRefresh()
        settle()

        answerAll(highlight = highlightCards.map { it.copy(heartsCount = it.heartsCount + 10) })
        settle()

        assertEquals(HeartEntry(5, hearted = false, pending = true), vm.state.value.hearts["kudos-1"])
        assertEquals(HeartEntry(13, hearted = true, pending = false), vm.state.value.hearts["kudos-2"])
        val refreshed = highlightCards.map { it.copy(heartsCount = it.heartsCount + 10) }
        assertEquals(BlockState.Loaded(refreshed), vm.state.value.highlight)
    }

    @Test
    fun `heart entries settled by a write are not reverted by a refresh starting or a Close`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onHeartTap("kudos-1")
        settle()
        hearts.adds.complete(HeartWriteResult.Done)
        settle()
        kudos.oneKudos.complete(LoadResult.Success(highlightCards[0].copy(heartsCount = 6, heartedByMe = true)))
        settle()

        vm.onPullToRefresh()
        settle()
        assertEquals(HeartEntry(6, hearted = true, pending = false), vm.state.value.hearts["kudos-1"])
        kudos.highlight.complete(LoadResult.Failure)
        settle()
        vm.onErrorClose()

        assertEquals(HeartEntry(6, hearted = true, pending = false), vm.state.value.hearts["kudos-1"])
    }

    @Test
    fun `a list answer sent before a heart settled does not undo it, a later one does`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onPullToRefresh() // both lists leave now, with the counts of before the heart
        settle()
        vm.onHeartTap("kudos-1")
        settle()
        hearts.adds.complete(HeartWriteResult.Done)
        settle()
        kudos.oneKudos.complete(LoadResult.Success(highlightCards[0].copy(heartsCount = 6, heartedByMe = true)))
        settle()

        answerAll(highlight = highlightCards.map { it.copy(heartsCount = it.heartsCount + 10) }) // the stale answer
        settle()
        assertEquals(HeartEntry(6, hearted = true, pending = false), vm.state.value.hearts["kudos-1"])
        assertEquals(HeartEntry(13, hearted = true, pending = false), vm.state.value.hearts["kudos-2"])

        vm.onPullToRefresh() // sent after the heart settled: its answer wins
        settle()
        answerAll(highlight = highlightCards.map { it.copy(heartsCount = 20) })
        settle()
        assertEquals(HeartEntry(20, hearted = false, pending = false), vm.state.value.hearts["kudos-1"])
    }
}
