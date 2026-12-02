package com.thanhdnv.saa.home

import java.time.Duration
import java.time.Instant

/**
 * The three countdown tiles, pre-padded to two digits (more digits for 100+ days). [reached] is true only once the
 * start has been reached: under a minute left shows `00` in every tile and is not reached yet.
 */
data class Countdown(val days: String, val hours: String, val minutes: String, val reached: Boolean)

object CountdownCalculator {
    private const val MINUTES_PER_HOUR = 60L
    private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
    private const val SECONDS_PER_MINUTE = 60L
    private const val MIN_DIGITS = 2

    private val atStart = Countdown("00", "00", "00", reached = true)

    /** Time left from [now] to [start], whole days, hours 0-23 and minutes 0-59, floored; at or past [start] all zeros. */
    fun remaining(now: Instant, start: Instant): Countdown {
        val left = Duration.between(now, start)
        if (left.isZero || left.isNegative) return atStart
        val totalMinutes = left.seconds / SECONDS_PER_MINUTE
        return Countdown(
            days = tile(totalMinutes / MINUTES_PER_DAY),
            hours = tile(totalMinutes % MINUTES_PER_DAY / MINUTES_PER_HOUR),
            minutes = tile(totalMinutes % MINUTES_PER_HOUR),
            reached = false,
        )
    }

    private fun tile(value: Long): String = value.toString().padStart(MIN_DIGITS, '0')
}
