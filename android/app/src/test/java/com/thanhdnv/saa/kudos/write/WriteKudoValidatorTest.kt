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

    private val id = "11111111-2222-3333-4444-555555555555"

    private fun contentError(markdown: String) = errorsOf(valid().copy(content = markdown))[WriteKudoField.Content]

    @Test
    fun `content counts visible characters, not markers, link addresses or ids`() {
        assertEquals(null, contentError("**" + "a".repeat(1000) + "**"))
        assertEquals(WriteKudoFieldError.TooLong, contentError("**" + "a".repeat(1001) + "**"))
        val longLink = "[" + "a".repeat(1000) + "](https://example.com/" + "p".repeat(500) + ")"
        assertEquals(null, contentError(longLink))
        assertEquals(WriteKudoFieldError.TooLong, contentError(longLink.replace("[a", "[aa")))
    }

    @Test
    fun `a mention counts its name only`() {
        assertEquals(null, contentError("@[Đức]($id) " + "a".repeat(996)))
        assertEquals(WriteKudoFieldError.TooLong, contentError("@[Đức]($id) " + "a".repeat(997)))
    }

    @Test
    fun `markdown over 4000 characters is RawTooLong while the visible text fits`() {
        val marked = "*a*".repeat(500) // 500 visible, 1500 raw
        assertEquals(null, contentError(marked))
        val rawAtLimit = "[a](https://e.co/" + "x".repeat(3982) + ")" // 4000 raw, 1 visible
        assertEquals(4000, rawAtLimit.length)
        assertEquals(null, contentError(rawAtLimit))
        val over = rawAtLimit + " b"
        assertEquals(WriteKudoFieldError.RawTooLong, contentError(over))
        assertFalse(validateWriteKudo(valid().copy(content = over)).canSend)
    }

    @Test
    fun `too long visible text wins over raw too long`() {
        assertEquals(WriteKudoFieldError.TooLong, contentError("*a*".repeat(1001) + "x".repeat(2000)))
    }

    @Test
    fun `empty list and quote items are required while typed stars stay visible text`() {
        // The editor never serializes a marker pair around nothing; "****" typed by hand is literal text (codec tolerance).
        assertEquals(null, contentError("****"))
        assertEquals(WriteKudoFieldError.Required, contentError("> "))
        assertEquals(WriteKudoFieldError.Required, contentError("> \n1. "))
        assertEquals(null, contentError("old plain text with * and _ left as typed"))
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
