package com.thanhdnv.saa.home

import com.thanhdnv.saa.language.AppLanguage
import java.time.Instant
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class EventDateFormatterTest {
    private val original = TimeZone.getDefault()

    @After
    fun restoreZone() = TimeZone.setDefault(original)

    /** 2026-12-26 00:00 +07 is 2026-12-25 17:00 UTC: the day must follow UTC+7, not the device zone. */
    private val start = Instant.parse("2026-12-25T17:00:00Z")

    @Test
    fun `formats the UTC+7 date per language whatever the device zone`() {
        for (zone in listOf("America/New_York", "Asia/Tokyo", "UTC", "Asia/Ho_Chi_Minh")) {
            TimeZone.setDefault(TimeZone.getTimeZone(zone))

            assertEquals(zone, "26/12/2026", EventDateFormatter.format(start, AppLanguage.VN))
            assertEquals(zone, "Dec 26, 2026", EventDateFormatter.format(start, AppLanguage.EN))
            assertEquals(zone, "2026年12月26日", EventDateFormatter.format(start, AppLanguage.JA))
        }
    }

    @Test
    fun `day rolls at 00 00 UTC+7 exactly`() {
        val oneSecondBefore = Instant.parse("2026-12-25T16:59:59Z")

        assertEquals("25/12/2026", EventDateFormatter.format(oneSecondBefore, AppLanguage.VN))
        assertEquals("26/12/2026", EventDateFormatter.format(start, AppLanguage.VN))
    }

    @Test
    fun `single digit day and month follow each pattern`() {
        val jan5 = Instant.parse("2027-01-04T17:00:00Z")

        assertEquals("05/01/2027", EventDateFormatter.format(jan5, AppLanguage.VN))
        assertEquals("Jan 5, 2027", EventDateFormatter.format(jan5, AppLanguage.EN))
        assertEquals("2027年1月5日", EventDateFormatter.format(jan5, AppLanguage.JA))
    }
}
