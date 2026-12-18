package com.thanhdnv.saa.kudos.write

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Review W6: content the editor could not turn into Markdown is never sent as the older form value; a readable edit clears it. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WriteKudoUnreadableContentTest : WriteKudoViewModelTestBase() {
    @Test
    fun `a send while the content is unreadable is refused with the send-failed toast and the form stays`() = runTest(dispatcher) {
        val vm = newViewModel()
        fillValidForm(vm)
        val events = collectEvents(vm)
        vm.onContentUnreadable()
        vm.onSend()
        settle()

        assertEquals(0, repo.sends.calls)
        assertEquals(WriteKudoPhase.Editing, vm.state.value.phase)
        assertEquals(listOf<WriteKudoEvent>(WriteKudoEvent.SendFailed), events)
        assertEquals("  Nội dung  ", vm.state.value.content)
    }

    @Test
    fun `the next readable content clears it and is what gets sent`() = runTest(dispatcher) {
        val vm = newViewModel()
        fillValidForm(vm)
        vm.onContentUnreadable()
        vm.onContentChange("Nội dung mới")
        vm.onSend()
        settle()

        assertFalse(vm.state.value.contentUnreadable)
        assertEquals("Nội dung mới", repo.sentRequests.single().content)
    }

    @Test
    fun `a reset form is readable`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onContentUnreadable()
        assertTrue(vm.state.value.contentUnreadable)
        vm.reset()
        assertFalse(vm.state.value.contentUnreadable)
    }
}
