package com.thanhdnv.saa.ui.kudos.write

import com.thanhdnv.saa.kudos.write.LinkDialogState
import com.thanhdnv.saa.kudos.write.OptionsState
import com.thanhdnv.saa.kudos.write.RecipientOption
import com.thanhdnv.saa.kudos.write.WriteKudoField
import com.thanhdnv.saa.kudos.write.WriteKudoFormState
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoFieldErrorUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoFieldUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoFormatUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoLinkDialogUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoPickerUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoRecipientUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The rich-text parts of the Write Kudo form as drawn (F007 BR-031, DEC-021, DEC-022, DEC-023): the content's own raw-length
 * error, the toolbar tiles lit by the editor, the link dialog and the "@" suggestion list.
 */
class WriteKudoUiMapperRichTextTest {
    private val nhat = RecipientOption("r1", "Dương Huỳnh Xuân Nhật", "CEVC1")
    private val duc = RecipientOption("r2", "Nguyễn Văn Đức", "CEVC2")
    private val nhatRow = WriteKudoRecipientUi("r1", "Dương Huỳnh Xuân Nhật", "CEVC1")
    private val ducRow = WriteKudoRecipientUi("r2", "Nguyễn Văn Đức", "CEVC2")

    private fun map(form: WriteKudoFormState, active: Set<WriteKudoFormatUi> = emptySet()) = WriteKudoUiMapper.toUi(form, active)

    @Test
    fun `BR-031 a touched content over the stored bound but not over 1000 visible shows its own error`() {
        val longLink = "[xem](https://a.vn/${"x".repeat(4_000)})" // 3 visible characters, over 4000 raw
        val touched = WriteKudoFormState(content = longLink, touched = setOf(WriteKudoField.Content))

        assertEquals(WriteKudoFieldErrorUi.RawTooLong, map(touched).errors[WriteKudoFieldUi.Content])
        assertEquals(WriteKudoFieldErrorUi.TooLong, map(touched.copy(content = "c".repeat(1_001))).errors[WriteKudoFieldUi.Content])
        assertNull("untouched: no error yet (FR-320)", map(touched.copy(touched = emptySet())).errors[WriteKudoFieldUi.Content])
    }

    @Test
    fun `DEC-021 the formats the editor reports at the caret light the toolbar as given`() {
        val active = setOf(WriteKudoFormatUi.Bold, WriteKudoFormatUi.Quote)

        assertEquals(active, map(WriteKudoFormState(), active).activeFormats)
        assertEquals(emptySet<WriteKudoFormatUi>(), map(WriteKudoFormState()).activeFormats)
    }

    @Test
    fun `DEC-022 the link dialog is closed, empty without an error, wrong with the error line, right with Chen enabled`() {
        fun dialog(url: String) = map(WriteKudoFormState(linkDialog = LinkDialogState(url))).linkDialog

        assertNull(map(WriteKudoFormState()).linkDialog)
        assertEquals(WriteKudoLinkDialogUi("", showError = false, canInsert = false), dialog(""))
        assertEquals(WriteKudoLinkDialogUi("a.vn", showError = true, canInsert = false), dialog("a.vn"))
        assertEquals(WriteKudoLinkDialogUi("https://a.vn", showError = false, canInsert = true), dialog("https://a.vn"))
    }

    @Test
    fun `DEC-023 the mention list is hidden without a query, a spinner until loaded, rows of name and department, hidden on no match`() {
        val loaded = WriteKudoFormState(recipients = OptionsState.Loaded(listOf(nhat, duc)))

        assertNull(map(loaded).mentionPopup)
        assertEquals(WriteKudoPickerUi.Loading, map(WriteKudoFormState(mentionQuery = "")).mentionPopup)
        assertEquals(WriteKudoPickerUi.Loading, map(WriteKudoFormState(mentionQuery = "", recipients = OptionsState.Loading)).mentionPopup)
        assertEquals(WriteKudoPickerUi.Ready(listOf(nhatRow, ducRow)), map(loaded.copy(mentionQuery = "")).mentionPopup)
        assertEquals(WriteKudoPickerUi.Ready(listOf(ducRow)), map(loaded.copy(mentionQuery = "duc")).mentionPopup)
        assertNull(map(loaded.copy(mentionQuery = "zzz")).mentionPopup)
    }

    @Test
    fun `DEC-023 a failed list shows the error row, only while an at query is open`() {
        val failed = WriteKudoFormState(mentionQuery = "du", mentionListFailed = true)

        assertEquals(WriteKudoPickerUi.Error, map(failed).mentionPopup)
        assertEquals(WriteKudoPickerUi.Error, map(failed.copy(mentionQuery = "")).mentionPopup)
        assertNull("the query ended", map(failed.copy(mentionQuery = null)).mentionPopup)
    }

    @Test
    fun `the Nguoi nhan picker and the mention list read the same loaded list without opening each other`() {
        val both = WriteKudoFormState(recipients = OptionsState.Loaded(listOf(nhat, duc)), mentionQuery = "duong")

        assertNull(map(both).recipientPicker)
        assertEquals(WriteKudoPickerUi.Ready(listOf(nhatRow)), map(both).mentionPopup)
    }
}
