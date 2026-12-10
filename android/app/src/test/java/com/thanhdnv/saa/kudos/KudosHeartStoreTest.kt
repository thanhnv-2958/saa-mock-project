package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.home.BlockState
import kotlin.concurrent.thread
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.ExperimentalForInheritanceCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * F006 SC-010: one heart entry per Kudos id for both lists (BR-009), at most one write in flight per Kudos (BR-008),
 * also for taps racing on two threads, no optimistic flip (count and colour change only from the server's re-read),
 * and every failure, a refused token included, restores the previous entry and reports once (FR-604).
 */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalForInheritanceCoroutinesApi::class)
internal class KudosHeartStoreTest {
    private val dispatcher = StandardTestDispatcher()
    // Not backgroundScope: advanceUntilIdle() never runs tasks queued only by background work.
    private val storeScope = CoroutineScope(SupervisorJob() + dispatcher)
    private val kudos = FakeKudosRepository()
    private val hearts = FakeKudosHeartRepository()
    private var failures = 0
    private var sessionReady = true
    private val card = sampleKudosRecord(id = CARD, heartsCount = 3)
    private val hearted = sampleKudosRecord(id = HEARTED, heartsCount = 7, heartedByMe = true)
    private val own = sampleKudosRecord(id = OWN, heartsCount = 2, sentByMe = true)
    private val state = RacingState(
        MutableStateFlow(KudosState(BlockState.Loaded(listOf(card, hearted, own)), BlockState.Loaded(listOf(card)))),
    )
    private val cardBefore = HeartEntry(3, hearted = false, pending = false)
    private val heartedBefore = HeartEntry(7, hearted = true, pending = false)

    private fun newStore() =
        KudosHeartStore(storeScope, state, { sessionReady }, kudos, hearts, onFailed = { failures++ })
            .also { it.onServerRecords(listOf(card, hearted, own), it.listRequestStamp()) }

    /** Taps the heart, lets the write leave, and answers it with [result]. */
    private fun TestScope.tapAndAnswer(store: KudosHeartStore, id: String, result: HeartWriteResult) {
        store.onHeartTap(id)
        settle()
        (if (id == HEARTED) hearts.removes else hearts.adds).complete(result)
        settle()
    }

    private fun TestScope.answerReRead(result: LoadResult<KudosRecord?>) {
        kudos.oneKudos.complete(result)
        settle()
    }

    private fun TestScope.settle() = advanceUntilIdle()

    private fun entry(id: String) = state.value.hearts.getValue(id)

    @Test
    fun `add then remove wait for the server and show the re-read count and colour`() = runTest(dispatcher) {
        val store = newStore()
        store.onHeartTap(CARD)
        assertEquals(cardBefore.copy(pending = true), entry(CARD))

        tapAndAnswer(store, CARD, HeartWriteResult.Done) // the extra tap is ignored: still pending
        assertEquals(listOf(CARD), hearts.adds.kudosIds)
        assertEquals(listOf(CARD), kudos.reReadIds)
        assertEquals(cardBefore.copy(pending = true), entry(CARD))

        answerReRead(LoadResult.Success(card.copy(heartsCount = 4, heartedByMe = true)))
        assertEquals(HeartEntry(4, hearted = true, pending = false), entry(CARD))

        store.onHeartTap(CARD) // now hearted: the next tap removes my heart
        settle()
        assertEquals(listOf(CARD), hearts.removes.kudosIds)
        hearts.removes.complete(HeartWriteResult.Done)
        settle()
        answerReRead(LoadResult.Success(card))
        assertEquals(cardBefore, entry(CARD))
        assertEquals(listOf(CARD), hearts.adds.kudosIds)
        assertEquals(0, failures)
    }

    @Test
    fun `taps on a pending kudos are ignored from any list or thread, other kudos still write`() = runTest(dispatcher) {
        val store = newStore()
        store.onHeartTap(CARD) // Highlight
        store.onHeartTap(CARD) // All Kudos shows the same entry, spinner included
        settle()
        store.onHeartTap(CARD)
        // A second thread taps HEARTED right after this tap read the state, before this tap marked it pending (W2).
        state.afterNextRead = { thread { store.onHeartTap(HEARTED) }.join() }
        store.onHeartTap(HEARTED)
        settle()
        assertEquals(listOf(CARD), hearts.adds.kudosIds)
        assertEquals(listOf(HEARTED), hearts.removes.kudosIds)
        assertTrue(entry(CARD).pending && entry(HEARTED).pending)
    }

    @Test
    fun `a heart that already exists is reconciled by the re-read, without an error`() = runTest(dispatcher) {
        val store = newStore()
        tapAndAnswer(store, CARD, HeartWriteResult.AlreadyHearted)
        assertEquals(listOf(CARD), kudos.reReadIds)

        answerReRead(LoadResult.Success(card.copy(heartsCount = 4, heartedByMe = true)))
        assertEquals(HeartEntry(4, hearted = true, pending = false), entry(CARD))
        assertEquals(0, failures)
    }

    @Test
    fun `a failed write (401 included) or an unready session restores the heart once`() = runTest(dispatcher) {
        val store = newStore()
        tapAndAnswer(store, CARD, HeartWriteResult.Failure) // the repository folds a 401 into Failure
        tapAndAnswer(store, HEARTED, HeartWriteResult.Failure)
        assertEquals(cardBefore, entry(CARD))
        assertEquals(heartedBefore, entry(HEARTED))
        assertEquals(2, failures)

        sessionReady = false
        store.onHeartTap(CARD)
        settle()
        assertEquals(listOf(CARD), hearts.adds.kudosIds) // nothing sent as anon
        assertEquals(cardBefore, entry(CARD))
        assertEquals(3, failures)
        assertTrue(kudos.reReadIds.isEmpty())
    }

    @Test
    fun `a re-read that fails, is refused or finds the kudos gone restores the heart`() = runTest(dispatcher) {
        val store = newStore()
        tapAndAnswer(store, CARD, HeartWriteResult.Done)
        answerReRead(LoadResult.Failure)
        assertEquals(cardBefore, entry(CARD))
        assertEquals(1, failures)

        tapAndAnswer(store, HEARTED, HeartWriteResult.Done)
        answerReRead(LoadResult.Unauthorized) // a heart flow never opens the session dialog
        assertEquals(heartedBefore, entry(HEARTED))
        assertEquals(2, failures)

        tapAndAnswer(store, HEARTED, HeartWriteResult.Done)
        answerReRead(LoadResult.Success(null))
        assertEquals(heartedBefore, entry(HEARTED))
        assertEquals(3, failures)
    }

    @Test
    fun `a server load replaces settled entries and keeps pending ones`() = runTest(dispatcher) {
        val store = newStore()
        store.onHeartTap(CARD)
        val newcomer = sampleKudosRecord(id = "kudos-new", heartsCount = 1)

        val rows = listOf(card.copy(heartsCount = 9), hearted.copy(heartedByMe = false), newcomer)
        store.onServerRecords(rows, store.listRequestStamp())

        assertEquals(cardBefore.copy(pending = true), entry(CARD))
        assertEquals(HeartEntry(7, hearted = false, pending = false), entry(HEARTED))
        assertEquals(HeartEntry(1, hearted = false, pending = false), entry("kudos-new"))
    }

    @Test
    fun `cancelling a write or its scope clears the spinner without an error`() = runTest(dispatcher) {
        val store = newStore()
        store.onHeartTap(CARD)
        settle()
        store.cancel() // sign-out, during the write
        settle()
        assertEquals(cardBefore, entry(CARD))
        assertEquals(0, hearts.adds.inFlight)

        tapAndAnswer(store, CARD, HeartWriteResult.Done) // the store still works after cancel()
        assertEquals(listOf(CARD, CARD), hearts.adds.kudosIds)
        storeScope.cancel() // the ViewModel cleared, during the re-read
        settle()
        assertEquals(cardBefore, entry(CARD))
        assertEquals(0, kudos.oneKudos.inFlight)
        assertEquals(0, failures)
    }

    /** [state]: [afterNextRead] runs once, right after a read returns and before that reader writes (two threads). */
    private class RacingState(private val real: MutableStateFlow<KudosState>) : MutableStateFlow<KudosState> by real {
        @Volatile var afterNextRead: (() -> Unit)? = null
        override var value: KudosState
            get() = real.value.also { afterNextRead?.also { afterNextRead = null }?.invoke() }
            set(next) { real.value = next }
    }

    private companion object {
        const val CARD = "kudos-card"
        const val HEARTED = "kudos-hearted"
        const val OWN = "kudos-own"
    }
}
