package com.thanhdnv.saa.language

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {
    @Test
    fun `known locale tags map to their language`() {
        assertEquals(AppLanguage.VN, AppLanguage.fromLocaleTag("vi"))
        assertEquals(AppLanguage.EN, AppLanguage.fromLocaleTag("en"))
        assertEquals(AppLanguage.JA, AppLanguage.fromLocaleTag("ja"))
    }

    @Test
    fun `region and case variants resolve by language part`() {
        assertEquals(AppLanguage.EN, AppLanguage.fromLocaleTag("en-GB"))
        assertEquals(AppLanguage.JA, AppLanguage.fromLocaleTag("JA_JP"))
    }

    @Test
    fun `null, blank or unknown tags fall back to VN`() {
        assertEquals(AppLanguage.VN, AppLanguage.fromLocaleTag(null))
        assertEquals(AppLanguage.VN, AppLanguage.fromLocaleTag(""))
        assertEquals(AppLanguage.VN, AppLanguage.fromLocaleTag("xx"))
    }
}
