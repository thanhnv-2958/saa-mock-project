package com.thanhdnv.saa.kudos.write

import com.thanhdnv.saa.content.LoadResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** SC-016 (VM part), US025 #1-2: SM-006 "@" suggestions on the shared recipient list (DEC-023). A failed list: [WriteKudoMentionListFailureTest]. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WriteKudoMentionSuggestionTest : WriteKudoViewModelTestBase() {
    private val people = listOf(
        RecipientOption("r1", "Nguyễn An", "CEVC1"),
        RecipientOption("r2", "Trần Bình", "CEVC2"),
        RecipientOption("r3", "Lê Đức", "CEVC1"),
    )

    private fun WriteKudoViewModel.suggestions() = state.value.mentionSuggestions()

    private fun TestScope.loadedForMention(vm: WriteKudoViewModel) {
        vm.onMentionQueryChange("")
        settle()
        repo.recipients.complete(LoadResult.Success(people))
        settle()
    }

    // --- SM-006 ---

    @Test
    fun `at with the recipients not loaded starts one load and shows the spinner`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onMentionQueryChange("")
        settle()
        assertEquals(1, repo.recipients.calls)
        assertEquals(OptionsState.Loading, vm.state.value.recipients)
        assertEquals(MentionSuggestions.Loading, vm.suggestions())
        vm.onMentionQueryChange("n")
        settle()
        assertEquals(1, repo.recipients.calls)
        assertEquals(MentionSuggestions.Loading, vm.suggestions())
    }

    @Test
    fun `a loaded list opens on a bare at with everyone and narrows by folded query`() = runTest(dispatcher) {
        val vm = newViewModel()
        loadedForMention(vm)
        assertEquals(MentionSuggestions.Rows(people), vm.suggestions())

        vm.onMentionQueryChange("ng")
        assertEquals(MentionSuggestions.Rows(listOf(people[0])), vm.suggestions())
        vm.onMentionQueryChange("duc")
        assertEquals(MentionSuggestions.Rows(listOf(people[2])), vm.suggestions())
        vm.onMentionQueryChange("NGUYEN")
        assertEquals(MentionSuggestions.Rows(listOf(people[0])), vm.suggestions())
    }

    @Test
    fun `no match hides the popup and a null query closes it`() = runTest(dispatcher) {
        val vm = newViewModel()
        loadedForMention(vm)
        vm.onMentionQueryChange("zzz")
        assertNull(vm.suggestions())
        assertEquals("zzz", vm.state.value.mentionQuery)
        vm.onMentionQueryChange("n")
        assertTrue(vm.suggestions() is MentionSuggestions.Rows)
        vm.onMentionQueryChange(null)
        assertNull(vm.suggestions())
        assertNull(vm.state.value.mentionQuery)
    }

    @Test
    fun `picking returns the sunner and closes the list without choosing a recipient`() = runTest(dispatcher) {
        val vm = newViewModel()
        loadedForMention(vm)
        vm.onMentionQueryChange("tran")
        assertEquals(people[1], vm.onMentionPicked("r2"))
        assertNull(vm.state.value.mentionQuery)
        assertNull(vm.suggestions())
        assertNull(vm.state.value.recipient)
        assertNull(vm.onMentionPicked("r2"))
    }

    @Test
    fun `picking an unknown id or with the list closed returns nothing`() = runTest(dispatcher) {
        val vm = newViewModel()
        loadedForMention(vm)
        assertNull(vm.onMentionPicked("nobody"))
        assertEquals("", vm.state.value.mentionQuery)
        vm.onMentionQueryChange(null)
        assertNull(vm.onMentionPicked("r1"))
    }

    @Test
    fun `the recipient picker afterwards reuses the list the at loaded`() = runTest(dispatcher) {
        val vm = newViewModel()
        loadedForMention(vm)
        vm.onRecipientFieldTap()
        settle()
        assertEquals(1, repo.recipients.calls)
        assertEquals(OptionsState.Loaded(people), vm.state.value.recipients)
        assertTrue(vm.state.value.recipientPickerOpen)
        assertNull(vm.state.value.mentionQuery)
    }

    @Test
    fun `an at while the picker's load is in flight shares it`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onRecipientFieldTap()
        settle()
        vm.onMentionQueryChange("")
        settle()
        assertEquals(1, repo.recipients.calls)
    }

    @Test
    fun `opening a picker closes the mention list`() = runTest(dispatcher) {
        val vm = newViewModel()
        loadedForMention(vm)
        vm.onAddHashtagTap()
        assertNull(vm.state.value.mentionQuery)
    }


    @Test
    fun `opening the link dialog closes the mention list`() = runTest(dispatcher) {
        val vm = newViewModel()
        loadedForMention(vm)
        vm.onLinkTap()
        assertNull(vm.state.value.mentionQuery)
    }


    @Test
    fun `a mention query while sending starts no load`() = runTest(dispatcher) {
        val vm = newViewModel()
        fillValidForm(vm) // loads recipients already
        val calls = repo.recipients.calls
        vm.onSend()
        settle()
        vm.onMentionQueryChange("x")
        settle()
        assertEquals(calls, repo.recipients.calls)
    }
}
