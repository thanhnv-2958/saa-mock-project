package com.thanhdnv.saa.kudos.richtext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** SC-016 rule rows: BR-031 visible length, BR-033 / FR-610 link addresses, FR-324 mention trigger. */
class KudosRichTextRulesTest {
    private val id = "11111111-2222-3333-4444-555555555555"

    private fun length(markdown: String) = KudosRichTextRules.visibleLength(markdown)

    @Test
    fun `visible length counts plain text`() {
        assertEquals(0, length(""))
        assertEquals(3, length("abc"))
        assertEquals(1000, length("a".repeat(1000)))
        assertEquals(1001, length("a".repeat(1001)))
    }

    @Test
    fun `markers prefixes and urls are not counted`() {
        assertEquals(3, length("**abc**"))
        assertEquals(3, length("*a* ~~b~~"))
        assertEquals(5, length("[hello](https://example.com/a/very/long/path)"))
        assertEquals(1, length("1. a"))
        assertEquals(1, length("> a"))
        assertEquals(3, length("\\*a\\*"))
    }

    @Test
    fun `a mention counts its name without the at sign`() {
        assertEquals(3, length("@[Đức]($id)"))
        assertEquals(7, length("hi @[Đức]($id)!"))
    }

    @Test
    fun `each block break counts one character`() {
        assertEquals(3, length("a\nb"))
        assertEquals(3, length("1. a\n2. b"))
        assertEquals(4, length("> q\n\nb"))
    }

    @Test
    fun `outer whitespace and trailing empty lines are not counted`() {
        assertEquals(1, length("  a \n\n\n"))
    }

    @Test
    fun `length counts utf-16 units like the validator`() {
        assertEquals(2, length("🎉"))
    }

    @Test
    fun `has visible text is false for markers and blanks only`() {
        listOf("", "   ", "\n \n", "1. ", "> ", "1. \n> ", "[ ](https://a.io)", "@[ ]($id)", "\u200B", " \u200B\n\u200B").forEach {
            assertFalse("blank: [$it]", KudosRichTextRules.hasVisibleText(it))
        }
        listOf("a", "**a**", "[x](https://a.io)", "@[Đức]($id)", "1. a", "\\*").forEach {
            assertTrue("visible: [$it]", KudosRichTextRules.hasVisibleText(it))
        }
    }

    @Test
    fun `format characters and blank fillers are not visible text`() {
        val invisible = listOf(
            "‌", "‍", "‎‏", "⁠", "﻿", "­", "‮", "⁦⁩", "͏",
            "ㅤ", "ᅟ", "ᅠ", "ﾠ", "⠀", "󠀁", // U+E0001, a format character outside the BMP
            "**‍**", " ⁠\nㅤ ", "1. ﻿", "> ⠀", "[⠀](https://a.io)", "@[ㅤ]($id)",
        )
        invisible.forEach { assertFalse("blank: [${it.escaped()}]", KudosRichTextRules.hasVisibleText(it)) }
        listOf("a‍", "​b", "⠀x", "👍🏽", " é").forEach {
            assertTrue("visible: [${it.escaped()}]", KudosRichTextRules.hasVisibleText(it))
        }
    }

    private fun String.escaped() = map { if (it.code in 0x21..0x7E) "$it" else "\\u%04X".format(it.code) }.joinToString("")

    @Test
    fun `http and https addresses are allowed in any case and trimmed`() {
        listOf("http://a.io", "https://a.io/x?y=1#z", "HTTP://A.IO", "HtTpS://a.io", "  https://a.io  ").forEach {
            assertTrue("allowed: [$it]", KudosRichTextRules.isAllowedLinkUrl(it))
        }
    }

    @Test
    fun `other schemes and malformed addresses are refused`() {
        listOf(
            "ftp://a.io", "javascript:alert(1)", "intent://x#Intent;end", "tel:123", "", "   ", "example.com", "//a.io",
            "https:/a.io", "http://", "https://a b", "https://a.io\nb", "mailto:a@b.io", "file:///etc/passwd",
        ).forEach { assertFalse("refused: [$it]", KudosRichTextRules.isAllowedLinkUrl(it)) }
    }

    @Test
    fun `a mention opens at line start or after whitespace`() {
        assertTrue(KudosRichTextRules.isMentionTriggerAt("@a", 0))
        assertTrue(KudosRichTextRules.isMentionTriggerAt("hi @a", 3))
        assertTrue(KudosRichTextRules.isMentionTriggerAt("hi\n@a", 3))
        assertTrue(KudosRichTextRules.isMentionTriggerAt("hi  @", 4))
    }

    @Test
    fun `a mention does not open inside a word or from a bad index`() {
        assertFalse(KudosRichTextRules.isMentionTriggerAt("a@b.com", 1))
        assertFalse(KudosRichTextRules.isMentionTriggerAt("a@", 1))
        assertFalse(KudosRichTextRules.isMentionTriggerAt("hi a", 3))
        assertFalse(KudosRichTextRules.isMentionTriggerAt("@a", -1))
        assertFalse(KudosRichTextRules.isMentionTriggerAt("@a", 2))
        assertFalse(KudosRichTextRules.isMentionTriggerAt("", 0))
    }

    @Test
    fun `the raw limit constant matches the database check`() {
        assertEquals(4000, KUDOS_CONTENT_RAW_MAX_LENGTH)
    }
}
