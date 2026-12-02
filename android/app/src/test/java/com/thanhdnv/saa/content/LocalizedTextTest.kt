package com.thanhdnv.saa.content

import com.thanhdnv.saa.language.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalizedTextTest {
    private val full = LocalizedText(vn = "Xin chào", en = "Hello", ja = "こんにちは")

    @Test
    fun `each language picks its own column`() {
        assertEquals("Xin chào", full.pick(AppLanguage.VN))
        assertEquals("Hello", full.pick(AppLanguage.EN))
        assertEquals("こんにちは", full.pick(AppLanguage.JA))
    }

    @Test
    fun `null EN falls back to VN`() {
        assertEquals("Xin chào", LocalizedText(vn = "Xin chào", en = null, ja = "こんにちは").pick(AppLanguage.EN))
    }

    @Test
    fun `blank JA falls back to VN`() {
        assertEquals("Xin chào", LocalizedText(vn = "Xin chào", en = "Hello", ja = "  \n").pick(AppLanguage.JA))
        assertEquals("Xin chào", LocalizedText(vn = "Xin chào", en = "Hello", ja = "").pick(AppLanguage.JA))
    }

    @Test
    fun `a missing language never affects the other languages`() {
        val partial = LocalizedText(vn = "Xin chào", en = null, ja = "こんにちは")
        assertEquals("こんにちは", partial.pick(AppLanguage.JA))
        assertEquals("Xin chào", partial.pick(AppLanguage.VN))
    }

    @Test
    fun `non-blank values are returned verbatim`() {
        assertEquals(" Hello ", LocalizedText(vn = "Xin chào", en = " Hello ", ja = null).pick(AppLanguage.EN))
    }

    @Test
    fun `fields fall back independently of each other`() {
        val name = LocalizedText(vn = "Tên", en = "Name", ja = null)
        val description = LocalizedText(vn = "Mô tả", en = null, ja = null)
        assertEquals("Name", name.pick(AppLanguage.EN))
        assertEquals("Mô tả", description.pick(AppLanguage.EN))
    }
}
