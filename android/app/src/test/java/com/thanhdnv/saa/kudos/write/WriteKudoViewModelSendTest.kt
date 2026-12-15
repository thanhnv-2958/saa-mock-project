package com.thanhdnv.saa.kudos.write

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.content.LoadResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** SC-009 / SC-013 (app part): SM-005 send, upload and failure edges, BR-024, BR-026, BR-029, BR-030, DEC-017, DEC-018. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WriteKudoViewModelSendTest : WriteKudoViewModelTestBase() {
    private fun TestScope.sendingViewModel(images: List<String> = emptyList()) = newViewModel().also {
        fillValidForm(it, images)
        it.onSend()
        settle()
    }

    @Test
    fun `three rapid taps send once and the form is locked`() = runTest(dispatcher) {
        val vm = newViewModel()
        fillValidForm(vm)
        vm.onSend()
        vm.onSend()
        vm.onSend()
        settle()

        assertEquals(1, repo.sends.calls)
        assertEquals(WriteKudoPhase.SendingKudo, vm.state.value.phase)
        assertTrue(vm.isSending)
    }

    @Test
    fun `an invalid form is not sent`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onTitleChange("only a title")
        vm.onSend()
        settle()
        assertEquals(0, repo.sends.calls)
        assertEquals(WriteKudoPhase.Editing, vm.state.value.phase)
        assertFalse(vm.isSending)
    }

    @Test
    fun `the request carries trimmed text, the ids and the form Kudos id`() = runTest(dispatcher) {
        val vm = newViewModel()
        val id = vm.state.value.kudosId
        fillValidForm(vm)
        vm.onSend()
        settle()

        assertEquals(
            SendKudosRequest(
                kudosId = id,
                receiverId = "r1",
                title = "Cảm ơn",
                content = "Nội dung",
                hashtagIds = listOf("h1"),
                isAnonymous = false,
                anonymousName = null,
            ),
            repo.sentRequests.single(),
        )
    }

    @Test
    fun `anonymous sends the trimmed nickname, off sends none even when text remains (BR-024)`() = runTest(dispatcher) {
        val vm = newViewModel()
        fillValidForm(vm)
        vm.onAnonymousChange(true)
        vm.onNicknameChange("  Doraemon ")
        vm.onSend()
        settle()
        assertEquals(true to "Doraemon", repo.sentRequests.last().let { it.isAnonymous to it.anonymousName })
        repo.sends.complete(LoadResult.Failure)
        settle()

        vm.onAnonymousChange(false)
        vm.onSend()
        settle()
        assertEquals(false to null, repo.sentRequests.last().let { it.isAnonymous to it.anonymousName })
    }

    @Test
    fun `a missing nickname blocks the anonymous send`() = runTest(dispatcher) {
        val vm = newViewModel()
        fillValidForm(vm)
        vm.onAnonymousChange(true)
        vm.onSend()
        settle()
        assertEquals(0, repo.sends.calls)
    }

    @Test
    fun `a failure goes back to editing with the same data and one event, and resend reuses the id`() =
        runTest(dispatcher) {
            val vm = newViewModel()
            val events = collectEvents(vm)
            fillValidForm(vm, listOf("u1", "u2"))
            val before = vm.state.value
            vm.onSend()
            settle()
            repo.sends.complete(LoadResult.Failure)
            settle()

            assertEquals(before, vm.state.value)
            assertEquals(listOf<WriteKudoEvent>(WriteKudoEvent.SendFailed), events)
            assertTrue(repo.uploadCalls.isEmpty())

            vm.onSend()
            settle()
            assertEquals(2, repo.sentRequests.size)
            assertEquals(repo.sentRequests[0].kudosId, repo.sentRequests[1].kudosId)
            assertEquals(before.kudosId, repo.sentRequests[1].kudosId)
        }

    @Test
    fun `a session that is not ready fails the send without a request`() = runTest(dispatcher) {
        val vm = newViewModel()
        val events = collectEvents(vm)
        fillValidForm(vm)
        auth.readyGate = CompletableDeferred(false)
        vm.onSend()
        settle()

        assertEquals(0, repo.sends.calls)
        assertEquals(WriteKudoPhase.Editing, vm.state.value.phase)
        assertEquals(listOf<WriteKudoEvent>(WriteKudoEvent.SendFailed), events)
    }

    @Test
    fun `success without images resets the form with a new id and sends Sent(0)`() = runTest(dispatcher) {
        val vm = newViewModel()
        val events = collectEvents(vm)
        val firstId = vm.state.value.kudosId
        fillValidForm(vm)
        vm.onSend()
        settle()
        repo.sends.complete(LoadResult.Success(firstId))
        settle()

        assertEquals(listOf<WriteKudoEvent>(WriteKudoEvent.Sent(0)), events)
        assertNotEquals(firstId, vm.state.value.kudosId)
        assertEquals(WriteKudoFormState(kudosId = vm.state.value.kudosId), vm.state.value)
        assertTrue(repo.uploadCalls.isEmpty())
    }

    @Test
    fun `success with images uploads under the Kudos id, shows UploadingImages and reports failed ones`() =
        runTest(dispatcher) {
            val vm = newViewModel()
            val events = collectEvents(vm)
            val firstId = vm.state.value.kudosId
            fillValidForm(vm, listOf("u1", "u2", "u3"))
            vm.onSend()
            settle()
            repo.sends.complete(LoadResult.Success(firstId))
            testScheduler.runCurrent() // not settle(): idling would run the image-phase timeout

            assertEquals(WriteKudoPhase.UploadingImages, vm.state.value.phase)
            assertTrue(vm.isSending)
            assertEquals(listOf(firstId to listOf("u1", "u2", "u3")), repo.uploadCalls)
            assertTrue(events.isEmpty())

            repo.completeUpload(failed = 1)
            settle()
            assertEquals(listOf<WriteKudoEvent>(WriteKudoEvent.Sent(1)), events)
            assertEquals(WriteKudoFormState(kudosId = vm.state.value.kudosId), vm.state.value)
            assertNotEquals(firstId, vm.state.value.kudosId)
        }

    @Test
    fun `a 401 with a rejected session returns to editing without a toast event`() = runTest(dispatcher) {
        auth.validationOutcome = AuthSessionState.Rejected(EMAIL)
        val vm = newViewModel()
        val events = collectEvents(vm)
        fillValidForm(vm)
        val before = vm.state.value
        vm.onSend()
        settle()
        repo.sends.complete(LoadResult.Unauthorized)
        settle()

        assertEquals(before, vm.state.value)
        assertEquals(emptyList<WriteKudoEvent>(), events)
        assertEquals(1, auth.validateCalls)
    }

    @Test
    fun `a 401 while the session stays valid is an ordinary send failure`() = runTest(dispatcher) {
        auth.validationOutcome = null
        val vm = newViewModel()
        val events = collectEvents(vm)
        fillValidForm(vm)
        vm.onSend()
        settle()
        repo.sends.complete(LoadResult.Unauthorized)
        settle()

        assertEquals(WriteKudoPhase.Editing, vm.state.value.phase)
        assertEquals(listOf<WriteKudoEvent>(WriteKudoEvent.SendFailed), events)
    }

    @Test
    fun `every input and reset are ignored while sending`() = runTest(dispatcher) {
        val vm = sendingViewModel(listOf("u1"))
        val before = vm.state.value
        assertEquals(WriteKudoPhase.SendingKudo, before.phase)

        vm.onTitleChange("x")
        vm.onContentChange("x")
        vm.onNicknameChange("x")
        vm.onAnonymousChange(true)
        vm.onFieldBlur(WriteKudoField.Title)
        vm.onRecipientFieldTap()
        vm.onRecipientQueryChange("x")
        vm.onRecipientPicked("r2")
        vm.onRecipientPickerDismiss()
        vm.onAddHashtagTap()
        vm.onHashtagPicked("h2")
        vm.onHashtagPickerDismiss()
        vm.onRemoveHashtag("h1")
        vm.onImagesPicked(listOf("u9"))
        vm.onRemoveImage(0)
        vm.reset()
        settle()

        assertEquals(before, vm.state.value)
    }

    @Test
    fun `every input is ignored while uploading images too`() = runTest(dispatcher) {
        val vm = sendingViewModel(listOf("u1"))
        repo.sends.complete(LoadResult.Success(vm.state.value.kudosId))
        testScheduler.runCurrent() // not settle(): idling would run the image-phase timeout
        val before = vm.state.value
        assertEquals(WriteKudoPhase.UploadingImages, before.phase)
        vm.onTitleChange("x")
        vm.onRemoveImage(0)
        vm.reset()
        vm.onSend()
        testScheduler.runCurrent()
        assertEquals(before, vm.state.value)
        assertEquals(1, repo.sends.calls)
    }

    @Test
    fun `signing out during a send drops the form and nothing is reported afterwards`() = runTest(dispatcher) {
        val vm = newViewModel()
        val events = collectEvents(vm)
        val firstId = vm.state.value.kudosId
        fillValidForm(vm)
        vm.onSend()
        settle()
        auth.sessionState.value = AuthSessionState.SignedOut
        settle()

        assertEquals(WriteKudoFormState(kudosId = vm.state.value.kudosId), vm.state.value)
        assertNotEquals(firstId, vm.state.value.kudosId)
        assertFalse(vm.isSending)
        assertEquals(0, repo.sends.inFlight)
        assertEquals(emptyList<WriteKudoEvent>(), events)
    }
}
