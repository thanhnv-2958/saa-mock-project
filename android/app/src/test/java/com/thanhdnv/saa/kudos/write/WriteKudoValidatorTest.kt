package com.thanhdnv.saa.kudos.write

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** SC-008 / BR-019: every field is validated; the UI shows the touched ones only. */
class WriteKudoValidatorTest {
    private val recipient = RecipientOption("r1", "Nhật", "CEVC1")
    private val tag = HashtagOption("h1", "BE OPTIMISTIC")

    private fun valid() = WriteKudoFormState(
        recipient = recipient,
        title = "Cảm ơn",
        content = "Nội dung",
        hashtags = listOf(tag),
    )

    private fun errorsOf(form: WriteKudoFormState) = validateWriteKudo(form).errors

    @Test
    fun `a complete form has no error and can be sent`() {
        val result = validateWriteKudo(valid())
        assertEquals(emptyMap<WriteKudoField, WriteKudoFieldError>(), result.errors)
        assertTrue(result.canSend)
    }

    @Test
    fun `an empty form misses recipient title content and hashtags`() {
        val result = validateWriteKudo(WriteKudoFormState())
        assertEquals(
            mapOf(
                WriteKudoField.Recipient to WriteKudoFieldError.Required,
                WriteKudoField.Title to WriteKudoFieldError.Required,
                WriteKudoField.Content to WriteKudoFieldError.Required,
                WriteKudoField.Hashtags to WriteKudoFieldError.Required,
            ),
            result.errors,
        )
        assertFalse(result.canSend)
    }

    @Test
    fun `blank and whitespace-only text is required`() {
        assertEquals(WriteKudoFieldError.Required, errorsOf(valid().copy(title = "   \n "))[WriteKudoField.Title])
        assertEquals(WriteKudoFieldError.Required, errorsOf(valid().copy(content = " \t "))[WriteKudoField.Content])
    }

    @Test
    fun `title 100 passes and 101 is too long`() {
        assertTrue(validateWriteKudo(valid().copy(title = "a".repeat(100))).canSend)
        val result = validateWriteKudo(valid().copy(title = "a".repeat(101)))
        assertEquals(WriteKudoFieldError.TooLong, result.errors[WriteKudoField.Title])
        assertFalse(result.canSend)
    }

    @Test
    fun `content 1000 passes and 1001 is too long`() {
        assertTrue(validateWriteKudo(valid().copy(content = "a".repeat(1000))).canSend)
        assertEquals(WriteKudoFieldError.TooLong, errorsOf(valid().copy(content = "a".repeat(1001)))[WriteKudoField.Content])
    }

    @Test
    fun `length counts the trimmed text`() {
        assertTrue(validateWriteKudo(valid().copy(title = "  " + "a".repeat(100) + "  ")).canSend)
    }

    @Test
    fun `nickname is checked only when anonymous`() {
        assertTrue(validateWriteKudo(valid().copy(isAnonymous = false, nickname = "a".repeat(80))).canSend)
        assertEquals(
            WriteKudoFieldError.Required,
            errorsOf(valid().copy(isAnonymous = true, nickname = "  "))[WriteKudoField.Nickname],
        )
        assertTrue(validateWriteKudo(valid().copy(isAnonymous = true, nickname = "a".repeat(50))).canSend)
        assertEquals(
            WriteKudoFieldError.TooLong,
            errorsOf(valid().copy(isAnonymous = true, nickname = "a".repeat(51)))[WriteKudoField.Nickname],
        )
    }

    @Test
    fun `zero hashtags is required and one to five pass`() {
        assertEquals(WriteKudoFieldError.Required, errorsOf(valid().copy(hashtags = emptyList()))[WriteKudoField.Hashtags])
        for (count in 1..5) {
            val tags = List(count) { HashtagOption("h$it", "tag$it") }
            assertTrue("$count hashtags", validateWriteKudo(valid().copy(hashtags = tags)).canSend)
        }
    }

    @Test
    fun `no recipient is required`() {
        assertEquals(WriteKudoFieldError.Required, errorsOf(valid().copy(recipient = null))[WriteKudoField.Recipient])
    }

    @Test
    fun `images are optional`() {
        assertTrue(validateWriteKudo(valid().copy(imageUris = emptyList())).canSend)
    }
}
