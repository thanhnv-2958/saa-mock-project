package com.thanhdnv.saa.ui.kudos.write

import com.thanhdnv.saa.kudos.write.HashtagOption
import com.thanhdnv.saa.kudos.write.OptionsState
import com.thanhdnv.saa.kudos.write.RecipientOption
import com.thanhdnv.saa.kudos.write.WriteKudoField
import com.thanhdnv.saa.kudos.write.WriteKudoFormState
import com.thanhdnv.saa.kudos.write.WriteKudoPhase
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoFieldErrorUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoFieldUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoHashtagUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoPickerUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoRecipientUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoSendButtonUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Write Kudo form as drawn (F007 DEC-014, DEC-015, DEC-016, DEC-019, FR-312, FR-320, FR-421): the send button, the
 * nickname, the add buttons, the errors of touched fields only, the two pickers and the lock while sending.
 */
class WriteKudoUiMapperTest {
    private val nhat = RecipientOption("r1", "Dương Huỳnh Xuân Nhật", "CEVC1")
    private val duc = RecipientOption("r2", "Nguyễn Văn Đức", "CEVC2")
    private val tags = (1..6).map { HashtagOption("h$it", "TAG $it") }

    /** A form that passes the validator: recipient, title, content, one hashtag. */
    private val valid = WriteKudoFormState(
        recipient = nhat, title = "Người truyền động lực", content = "Cảm ơn bạn", hashtags = listOf(tags[0]),
    )

    private fun map(form: WriteKudoFormState) = WriteKudoUiMapper.toUi(form, activeFormats = emptySet())

    @Test
    fun `an empty form is drawn empty, closed, unlocked, with no error and Gui di disabled`() {
        val ui = map(WriteKudoFormState())

        assertEquals("", ui.recipientText)
        assertNull(ui.recipientPicker)
        assertNull(ui.hashtagPicker)
        assertTrue(ui.canAddHashtag && ui.canAddImage)
        assertTrue(ui.errors.isEmpty())
        assertEquals(WriteKudoSendButtonUi.Disabled, ui.sendButton)
        assertFalse(ui.locked)
        assertFalse(ui.isAnonymous)
    }

    @Test
    fun `DEC-014 Gui di is disabled until the form is valid, enabled then, a spinner while sending`() {
        assertEquals(WriteKudoSendButtonUi.Disabled, map(valid.copy(title = "  ")).sendButton)
        assertEquals(WriteKudoSendButtonUi.Disabled, map(valid.copy(isAnonymous = true, nickname = "")).sendButton)
        assertEquals(WriteKudoSendButtonUi.Enabled, map(valid).sendButton)
        assertEquals(WriteKudoSendButtonUi.Sending, map(valid.copy(phase = WriteKudoPhase.SendingKudo)).sendButton)
        assertEquals(WriteKudoSendButtonUi.Sending, map(valid.copy(phase = WriteKudoPhase.UploadingImages)).sendButton)
    }

    @Test
    fun `an invalid form that is sending still shows the spinner, not Disabled`() {
        assertEquals(WriteKudoSendButtonUi.Sending, map(WriteKudoFormState(phase = WriteKudoPhase.SendingKudo)).sendButton)
    }

    @Test
    fun `FR-421 the form is locked in both sending phases and only then`() {
        assertFalse(map(valid).locked)
        assertTrue(map(valid.copy(phase = WriteKudoPhase.SendingKudo)).locked)
        assertTrue(map(valid.copy(phase = WriteKudoPhase.UploadingImages)).locked)
    }

    @Test
    fun `DEC-015 the anonymous flag and the nickname text reach the screen as typed`() {
        val ui = map(valid.copy(isAnonymous = true, nickname = "Doraemon"))

        assertTrue(ui.isAnonymous)
        assertEquals("Doraemon", ui.nickname)
        assertEquals(WriteKudoSendButtonUi.Enabled, ui.sendButton)
    }

    @Test
    fun `DEC-016 the hashtag add button hides at five chips, the chips stay in order`() {
        assertTrue(map(valid.copy(hashtags = tags.take(4))).canAddHashtag)
        val full = map(valid.copy(hashtags = tags.take(5)))

        assertFalse(full.canAddHashtag)
        assertEquals(tags.take(5).map { WriteKudoHashtagUi(it.id, it.name) }, full.hashtags)
    }

    @Test
    fun `DEC-019 the image add button hides at five photos, the uris stay in order`() {
        val uris = (1..5).map { "content://media/picker/$it" }

        assertTrue(map(valid.copy(imageUris = uris.take(4))).canAddImage)
        val full = map(valid.copy(imageUris = uris))
        assertFalse(full.canAddImage)
        assertEquals(uris, full.imageUris)
    }

    @Test
    fun `the recipient text is the chosen name while the picker is closed`() {
        assertEquals("Dương Huỳnh Xuân Nhật", map(valid).recipientText)
    }

    @Test
    fun `the recipient text is what is typed while the picker is open, even when a recipient is chosen`() {
        val ui = map(valid.copy(recipientPickerOpen = true, recipientQuery = "du", recipients = OptionsState.Loading))

        assertEquals("du", ui.recipientText)
    }

    @Test
    fun `the recipient picker is null when closed, a spinner while loading, rows once loaded`() {
        val open = valid.copy(recipientPickerOpen = true)
        assertNull(map(valid.copy(recipients = OptionsState.Loaded(listOf(nhat)))).recipientPicker)
        assertEquals(WriteKudoPickerUi.Loading, map(open.copy(recipients = OptionsState.Idle)).recipientPicker)
        assertEquals(WriteKudoPickerUi.Loading, map(open.copy(recipients = OptionsState.Loading)).recipientPicker)
        assertEquals(
            WriteKudoPickerUi.Ready(listOf(WriteKudoRecipientUi("r1", "Dương Huỳnh Xuân Nhật", "CEVC1"), WriteKudoRecipientUi("r2", "Nguyễn Văn Đức", "CEVC2"))),
            map(open.copy(recipients = OptionsState.Loaded(listOf(nhat, duc)))).recipientPicker,
        )
    }

    @Test
    fun `FR-312 the recipient rows are filtered by the query, diacritics and d-stroke ignored, empty when none match`() {
        val open = valid.copy(recipientPickerOpen = true, recipients = OptionsState.Loaded(listOf(nhat, duc)))

        assertEquals(
            WriteKudoPickerUi.Ready(listOf(WriteKudoRecipientUi("r2", "Nguyễn Văn Đức", "CEVC2"))),
            map(open.copy(recipientQuery = "duc")).recipientPicker,
        )
        assertEquals(WriteKudoPickerUi.Ready(emptyList<WriteKudoRecipientUi>()), map(open.copy(recipientQuery = "zzz")).recipientPicker)
    }

    @Test
    fun `the hashtag picker lists the loaded options without the chosen ones`() {
        val open = valid.copy(hashtags = listOf(tags[0], tags[2]), hashtagPickerOpen = true)

        assertNull(map(valid.copy(hashtagOptions = OptionsState.Loaded(tags))).hashtagPicker)
        assertEquals(WriteKudoPickerUi.Loading, map(open.copy(hashtagOptions = OptionsState.Loading)).hashtagPicker)
        assertEquals(
            WriteKudoPickerUi.Ready(listOf(1, 3, 4, 5).map { WriteKudoHashtagUi("h${it + 1}", "TAG ${it + 1}") }),
            map(open.copy(hashtagOptions = OptionsState.Loaded(tags.take(6)))).hashtagPicker,
        )
    }

    @Test
    fun `FR-320 an empty form shows no error until a field is touched, then only that field`() {
        val empty = WriteKudoFormState()
        assertTrue(map(empty).errors.isEmpty())

        assertEquals(
            mapOf(WriteKudoFieldUi.Title to WriteKudoFieldErrorUi.Required),
            map(empty.copy(touched = setOf(WriteKudoField.Title))).errors,
        )
        assertEquals(
            mapOf(WriteKudoFieldUi.Recipient to WriteKudoFieldErrorUi.Required, WriteKudoFieldUi.Hashtags to WriteKudoFieldErrorUi.Required),
            map(empty.copy(touched = setOf(WriteKudoField.Recipient, WriteKudoField.Hashtags))).errors,
        )
    }

    @Test
    fun `every field and error kind maps one to one, too long included`() {
        val form = WriteKudoFormState(
            title = "t".repeat(101), content = "c".repeat(1001), isAnonymous = true, nickname = "",
            touched = WriteKudoField.entries.toSet(),
        )

        assertEquals(
            mapOf(
                WriteKudoFieldUi.Recipient to WriteKudoFieldErrorUi.Required,
                WriteKudoFieldUi.Title to WriteKudoFieldErrorUi.TooLong,
                WriteKudoFieldUi.Content to WriteKudoFieldErrorUi.TooLong,
                WriteKudoFieldUi.Hashtags to WriteKudoFieldErrorUi.Required,
                WriteKudoFieldUi.Nickname to WriteKudoFieldErrorUi.Required,
            ),
            map(form).errors,
        )
    }

    @Test
    fun `a touched field that is valid, or a nickname while not anonymous, shows no error`() {
        val ui = map(valid.copy(touched = WriteKudoField.entries.toSet(), nickname = ""))

        assertTrue(ui.errors.isEmpty())
    }

    @Test
    fun `the field enum maps back to the form field one to one`() {
        for (field in WriteKudoFieldUi.entries) {
            assertEquals(WriteKudoField.valueOf(field.name), field.toField())
        }
    }
}
