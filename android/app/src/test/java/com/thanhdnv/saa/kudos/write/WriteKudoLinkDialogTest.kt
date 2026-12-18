package com.thanhdnv.saa.kudos.write

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** SC-016 (VM part): the Link dialog (DEC-022) and mention/link inputs ignored while sending (FR-421). */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WriteKudoLinkDialogTest : WriteKudoViewModelTestBase() {

    @Test
    fun `the link dialog opens empty with Insert disabled and no error`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onLinkTap()
        val dialog = vm.state.value.linkDialog!!
        assertEquals("", dialog.url)
        assertFalse(dialog.canInsert)
        assertFalse(dialog.showError)
        vm.onLinkUrlChange("   ")
        assertFalse(vm.state.value.linkDialog!!.showError)
    }

    @Test
    fun `wrong addresses disable Insert and show the error, valid ones enable it`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onLinkTap()
        for (bad in listOf("javascript:alert(1)", "ftp://a.vn", "a.vn", "https://", "https://a b.vn")) {
            vm.onLinkUrlChange(bad)
            val dialog = vm.state.value.linkDialog!!
            assertFalse(bad, dialog.canInsert)
            assertTrue(bad, dialog.showError)
        }
        vm.onLinkUrlChange("HTTPS://a.vn ")
        assertTrue(vm.state.value.linkDialog!!.canInsert)
        assertFalse(vm.state.value.linkDialog!!.showError)
    }

    @Test
    fun `confirm returns the trimmed address and closes`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onLinkTap()
        vm.onLinkUrlChange("  HTTPS://a.vn/x ")
        assertEquals("HTTPS://a.vn/x", vm.onLinkConfirm())
        assertNull(vm.state.value.linkDialog)
        assertNull(vm.onLinkConfirm())
    }

    @Test
    fun `confirm with a wrong or empty address returns nothing and keeps the dialog`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onLinkTap()
        assertNull(vm.onLinkConfirm())
        vm.onLinkUrlChange("ftp://a.vn")
        assertNull(vm.onLinkConfirm())
        assertEquals("ftp://a.vn", vm.state.value.linkDialog?.url)
    }

    @Test
    fun `dismiss closes the dialog and leaves the content alone`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onContentChange("**keep**")
        vm.onLinkTap()
        vm.onLinkUrlChange("https://a.vn")
        vm.onLinkDismiss()
        assertNull(vm.state.value.linkDialog)
        assertEquals("**keep**", vm.state.value.content)
        vm.onLinkUrlChange("https://b.vn")
        assertNull(vm.state.value.linkDialog)
    }

    @Test
    fun `mention and link inputs are ignored while sending`() = runTest(dispatcher) {
        val vm = newViewModel()
        fillValidForm(vm)
        vm.onMentionQueryChange("ng")
        vm.onLinkTap()
        vm.onLinkUrlChange("https://a.vn")
        vm.onSend()
        settle()
        val sending = vm.state.value
        assertEquals(WriteKudoPhase.SendingKudo, sending.phase)
        assertNull(sending.mentionQuery)

        vm.onMentionQueryChange("tr")
        assertNull(vm.onMentionPicked("r1"))
        assertNull(vm.onLinkConfirm())
        vm.onLinkUrlChange("https://b.vn")
        vm.onLinkDismiss()
        vm.onLinkTap()
        assertEquals(sending, vm.state.value)
    }
}
