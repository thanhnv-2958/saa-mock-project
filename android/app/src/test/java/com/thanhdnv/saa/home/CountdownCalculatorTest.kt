package com.thanhdnv.saa.home

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class CountdownCalculatorTest {
    private val start = Instant.parse("2026-12-25T17:00:00Z")

    private fun remaining(untilStart: Duration) = CountdownCalculator.remaining(start.minus(untilStart), start)

    @Test
    fun `splits the time left into days, hours and minutes`() {
        val left = Duration.ofDays(24).plusHours(3).plusMinutes(15)

        assertEquals(Countdown("24", "03", "15", reached = false), remaining(left))
    }

    @Test
    fun `exactly at the start and past it show zeros and reached`() {
        val zeros = Countdown("00", "00", "00", reached = true)

        assertEquals(zeros, remaining(Duration.ZERO))
        assertEquals(zeros, remaining(Duration.ofSeconds(-1)))
        assertEquals(zeros, remaining(Duration.ofDays(-40)))
    }

    @Test
    fun `under a minute left floors to zeros but is not reached yet`() {
        assertEquals(Countdown("00", "00", "00", reached = false), remaining(Duration.ofSeconds(59)))
        assertEquals(Countdown("00", "00", "00", reached = false), remaining(Duration.ofMillis(1)))
    }

    @Test
    fun `floors partial minutes rather than rounding`() {
        assertEquals(Countdown("00", "00", "01", reached = false), remaining(Duration.ofSeconds(119)))
        assertEquals(Countdown("00", "00", "02", reached = false), remaining(Duration.ofSeconds(120)))
    }

    @Test
    fun `minute, hour and day boundaries carry over`() {
        assertEquals(Countdown("00", "00", "59", reached = false), remaining(Duration.ofMinutes(59)))
        assertEquals(Countdown("00", "01", "00", reached = false), remaining(Duration.ofMinutes(60)))
        assertEquals(Countdown("00", "23", "59", reached = false), remaining(Duration.ofMinutes(24 * 60 - 1)))
        assertEquals(Countdown("01", "00", "00", reached = false), remaining(Duration.ofDays(1)))
    }

    @Test
    fun `more than 99 days keeps every digit`() {
        assertEquals(Countdown("120", "00", "00", reached = false), remaining(Duration.ofDays(120)))
        assertEquals(Countdown("1000", "05", "07", reached = false), remaining(Duration.ofDays(1000).plusHours(5).plusMinutes(7)))
    }
}
