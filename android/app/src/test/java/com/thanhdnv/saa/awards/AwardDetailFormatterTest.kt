package com.thanhdnv.saa.awards

import com.thanhdnv.saa.language.AppLanguage
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class AwardDetailFormatterTest {
    private val original = Locale.getDefault()

    @After
    fun restoreLocale() = Locale.setDefault(original)

    @Test
    fun `quantity pads to at least two digits and keeps longer counts whole`() {
        assertEquals("01", AwardDetailFormatter.quantity(1))
        assertEquals("02", AwardDetailFormatter.quantity(2))
        assertEquals("10", AwardDetailFormatter.quantity(10))
        assertEquals("120", AwardDetailFormatter.quantity(120))
    }

    @Test
    fun `money uses dot grouping and VNĐ for Vietnamese`() {
        assertEquals("15.000.000 VNĐ", AwardDetailFormatter.money(15_000_000, AppLanguage.VN))
        assertEquals("5.000.000 VNĐ", AwardDetailFormatter.money(5_000_000, AppLanguage.VN))
        assertEquals("999 VNĐ", AwardDetailFormatter.money(999, AppLanguage.VN))
        assertEquals("1.000 VNĐ", AwardDetailFormatter.money(1_000, AppLanguage.VN))
    }

    @Test
    fun `money uses comma grouping and VND for English and Japanese`() {
        assertEquals("15,000,000 VND", AwardDetailFormatter.money(15_000_000, AppLanguage.EN))
        assertEquals("15,000,000 VND", AwardDetailFormatter.money(15_000_000, AppLanguage.JA))
        assertEquals("999 VND", AwardDetailFormatter.money(999, AppLanguage.EN))
    }

    @Test
    fun `results do not depend on the device locale`() {
        for (locale in listOf(Locale.GERMANY, Locale.forLanguageTag("ar"), Locale.forLanguageTag("hi-IN"), Locale.forLanguageTag("vi-VN"), Locale.JAPAN)) {
            Locale.setDefault(locale)

            assertEquals("$locale", "01", AwardDetailFormatter.quantity(1))
            assertEquals("$locale", "120", AwardDetailFormatter.quantity(120))
            assertEquals("$locale", "15.000.000 VNĐ", AwardDetailFormatter.money(15_000_000, AppLanguage.VN))
            assertEquals("$locale", "15,000,000 VND", AwardDetailFormatter.money(15_000_000, AppLanguage.EN))
            assertEquals("$locale", "15,000,000 VND", AwardDetailFormatter.money(15_000_000, AppLanguage.JA))
        }
    }
}
