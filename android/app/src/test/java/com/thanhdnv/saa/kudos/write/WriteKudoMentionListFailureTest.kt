package com.thanhdnv.saa.kudos.write

import com.thanhdnv.saa.content.LoadResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * SM-006 on a failed Sunner list (review W3, popup error): the "@" that asked for it shows the error inside its popup (no toast, no
 * event, the typing goes on), the error lasts for that "@" session (no reload per keystroke) and a fresh "@" retries; the Người
 * nhận picker's failure is unchanged.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WriteKudoMentionListFailureTest : WriteKudoViewModelTestBase() {
    private val people = listOf(RecipientOption("r1", "Nguyễn An", "CEVC1"), RecipientOption("r3", "Lê Đức", "CEVC1"))

    private fun TestScope.failedAt(vm: WriteKudoViewModel): List<WriteKudoEvent> {
        val events = collectEvents(vm)
        vm.onMentionQueryChange("")
        settle()
        repo.recipients.complete(LoadResult.Failure)
        settle()
        return events
    }

    @Test
    fun `a failed list after an at shows the error in the popup, no event, and typing on neither reloads nor closes it`() = runTest(dispatcher) {
        val vm = newViewModel()
        val events = failedAt(vm)

        assertEquals("no toast", emptyList<WriteKudoEvent>(), events)
        assertEquals(MentionSuggestions.Failed, vm.state.value.mentionSuggestions())
        assertEquals(OptionsState.Idle, vm.state.value.recipients)

        vm.onMentionQueryChange("d") // the same "@" session goes on
        vm.onMentionQueryChange("du")
        settle()
        assertEquals("no load per keystroke", 1, repo.recipients.calls)
        assertEquals("du", vm.state.value.mentionQuery)
        assertEquals("the error row stays", MentionSuggestions.Failed, vm.state.value.mentionSuggestions())
        assertEquals("still no toast", emptyList<WriteKudoEvent>(), events)
    }

    @Test
    fun `the error row goes when the at query ends`() = runTest(dispatcher) {
        val vm = newViewModel()
        failedAt(vm)

        vm.onMentionQueryChange(null) // space, caret away or popup closed
        assertNull(vm.state.value.mentionSuggestions())
        assertFalse(vm.state.value.mentionListFailed)
    }

    @Test
    fun `a fresh at or a new at session retries the list`() = runTest(dispatcher) {
        val vm = newViewModel()
        failedAt(vm)

        vm.onMentionQueryChange("") // a bare "@" again
        settle()
        assertEquals(2, repo.recipients.calls)
        assertEquals("loading, not the old error", MentionSuggestions.Loading, vm.state.value.mentionSuggestions())
        repo.recipients.complete(LoadResult.Failure)
        settle()
        assertEquals(MentionSuggestions.Failed, vm.state.value.mentionSuggestions())

        vm.onMentionQueryChange(null) // the caret left the query
        vm.onMentionQueryChange("duc") // and came to one: a new session
        settle()
        assertEquals(3, repo.recipients.calls)
        repo.recipients.complete(LoadResult.Success(people))
        settle()
        assertEquals(MentionSuggestions.Rows(listOf(people[1])), vm.state.value.mentionSuggestions())
    }

    @Test
    fun `with the Nguoi nhan picker open the failure is the picker's even after an at`() = runTest(dispatcher) {
        val vm = newViewModel()
        val events = collectEvents(vm)
        vm.onMentionQueryChange("")
        settle()
        vm.onRecipientFieldTap() // shares the load in flight
        settle()
        repo.recipients.complete(LoadResult.Failure)
        settle()

        assertEquals(listOf<WriteKudoEvent>(WriteKudoEvent.OptionsLoadFailed), events)
        assertFalse(vm.state.value.recipientPickerOpen)
        assertEquals(1, repo.recipients.calls)
    }

    @Test
    fun `a list that fails after the at query ended gives no toast, the typing goes on`() = runTest(dispatcher) {
        val vm = newViewModel()
        val events = collectEvents(vm)
        vm.onMentionQueryChange("")
        settle()
        vm.onMentionQueryChange(null) // Backspace, a new line or the field left before the list came back
        repo.recipients.complete(LoadResult.Failure)
        settle()

        assertEquals("no toast mid-typing", emptyList<WriteKudoEvent>(), events)
        assertNull(vm.state.value.mentionSuggestions())
    }
}
