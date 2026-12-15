package com.thanhdnv.saa.kudos.write

import com.thanhdnv.saa.content.LoadResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Inspection W1: the image phase is bounded, so a stalled upload cannot keep the form locked after the Kudos is sent. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WriteKudoViewModelUploadTimeoutTest : WriteKudoViewModelTestBase() {
    private companion object {
        const val BOUND_MS = 60_000L
    }

    @Test
    fun `an upload that never completes ends as all images failed after the bound and the lock is released`() =
        runTest(dispatcher) {
            val vm = newViewModel()
            val events = collectEvents(vm)
            val id = vm.state.value.kudosId
            fillValidForm(vm, listOf("u1", "u2"))
            vm.onSend()
            settle()
            repo.sends.complete(LoadResult.Success(id))
            testScheduler.runCurrent() // not settle(): idling would run the timeout
            assertEquals(WriteKudoPhase.UploadingImages, vm.state.value.phase)

            testScheduler.advanceTimeBy(BOUND_MS - 1)
            testScheduler.runCurrent()
            assertEquals("still inside the bound", WriteKudoPhase.UploadingImages, vm.state.value.phase)
            assertTrue(vm.isSending)

            testScheduler.advanceTimeBy(2)
            testScheduler.runCurrent()
            assertEquals(listOf<WriteKudoEvent>(WriteKudoEvent.Sent(2)), events)
            assertFalse(vm.isSending)
            assertEquals(WriteKudoFormState(kudosId = vm.state.value.kudosId), vm.state.value)
        }

    @Test
    fun `an upload that completes inside the bound keeps its own failed count`() = runTest(dispatcher) {
        val vm = newViewModel()
        val events = collectEvents(vm)
        val id = vm.state.value.kudosId
        fillValidForm(vm, listOf("u1", "u2"))
        vm.onSend()
        settle()
        repo.sends.complete(LoadResult.Success(id))
        testScheduler.runCurrent() // not settle(): idling would run the timeout

        testScheduler.advanceTimeBy(BOUND_MS - 1)
        repo.completeUpload(failed = 1)
        testScheduler.runCurrent()
        assertEquals(listOf<WriteKudoEvent>(WriteKudoEvent.Sent(1)), events)
    }
}
