package com.thanhdnv.saa.kudos

import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** F005 BR-004 / D015: fixed ASCII formats, rendered in the zone the caller passes. */
internal class KudosTimeFormatterTest {
    private val utc: ZoneId = ZoneOffset.UTC
    private val hanoi: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
    private val newYork: ZoneId = ZoneId.of("America/New_York")
    private val savedLocale: Locale = Locale.getDefault()

    @Before
    fun useJapaneseDefaultLocale() = Locale.setDefault(Locale.JAPAN)

    @After
    fun restoreLocale() = Locale.setDefault(savedLocale)

    @Test
    fun `card time is HH mm dash MM slash DD slash YYYY`() {
        val at = OffsetDateTime.parse("2025-10-30T10:00:00Z")

        assertEquals("10:00 - 10/30/2025", KudosTimeFormatter.card(at, utc))
    }

    @Test
    fun `card time pads month, day and hour with zeros and uses the 24 hour clock`() {
        assertEquals("05:07 - 01/02/2025", KudosTimeFormatter.card(OffsetDateTime.parse("2025-01-02T05:07:00Z"), utc))
        assertEquals("23:59 - 12/31/2025", KudosTimeFormatter.card(OffsetDateTime.parse("2025-12-31T23:59:59Z"), utc))
    }

    @Test
    fun `the zone decides the clock, and a zone can move the date`() {
        val at = OffsetDateTime.parse("2025-10-30T20:30:00Z")

        assertEquals("20:30 - 10/30/2025", KudosTimeFormatter.card(at, utc))
        assertEquals("03:30 - 10/31/2025", KudosTimeFormatter.card(at, hanoi))
        assertEquals("16:30 - 10/30/2025", KudosTimeFormatter.card(at, newYork))
    }

    @Test
    fun `the offset the timestamp carries does not matter, only the instant`() {
        val at = OffsetDateTime.parse("2025-10-31T03:30:00+07:00")

        assertEquals("20:30 - 10/30/2025", KudosTimeFormatter.card(at, utc))
    }

    @Test
    fun `spotlight time is hh mm with an English AM or PM marker`() {
        assertEquals("08:30PM", KudosTimeFormatter.spotlight(OffsetDateTime.parse("2025-10-30T20:30:00Z"), utc))
        assertEquals("08:30AM", KudosTimeFormatter.spotlight(OffsetDateTime.parse("2025-10-30T08:30:00Z"), utc))
    }

    @Test
    fun `spotlight time shows noon and midnight as 12`() {
        assertEquals("12:00PM", KudosTimeFormatter.spotlight(OffsetDateTime.parse("2025-10-30T12:00:00Z"), utc))
        assertEquals("12:05AM", KudosTimeFormatter.spotlight(OffsetDateTime.parse("2025-10-30T00:05:00Z"), utc))
    }

    @Test
    fun `spotlight time follows the zone too`() {
        assertEquals("03:30AM", KudosTimeFormatter.spotlight(OffsetDateTime.parse("2025-10-30T20:30:00Z"), hanoi))
    }
}
