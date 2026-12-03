package com.thanhdnv.saa.home

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MinuteTickerTest {
    private val start = Instant.parse("2026-12-01T12:00:20Z")

    @Test
    fun `emits now at once and then on each minute boundary, not 60 seconds later`() = runTest {
        val ticks = mutableListOf<Instant>()
        backgroundScope.launch { minuteTicks(TestClock(testScheduler, start)).collect { ticks += it } }

        runCurrent()
        assertEquals(listOf(start), ticks)

        advanceTimeBy(39_999)
        runCurrent()
        assertEquals(1, ticks.size)

        advanceTimeBy(1) // 12:01:00.000
        runCurrent()
        assertEquals(listOf(start, Instant.parse("2026-12-01T12:01:00Z")), ticks)

        advanceTimeBy(60_000) // aligned now: next tick is a full minute away
        runCurrent()
        assertEquals(Instant.parse("2026-12-01T12:02:00Z"), ticks.last())
        assertEquals(3, ticks.size)
    }

    @Test
    fun `a wake-up before the wall clock reaches the boundary waits for it instead of ticking early`() = runTest {
        val ticks = mutableListOf<Instant>()
        val lagging = object : Clock() { // the delay (uptime) fires, but the wall clock is 300 ms behind it
            override fun getZone(): ZoneId = ZoneOffset.UTC

            override fun withZone(zone: ZoneId): Clock = this

            override fun instant(): Instant =
                start.plusMillis(if (testScheduler.currentTime == 0L) 0 else testScheduler.currentTime - 300)
        }
        backgroundScope.launch { minuteTicks(lagging).collect { ticks += it } }
        runCurrent()

        advanceTimeBy(40_000) // the delay is over, the wall clock still reads 12:00:59.700
        runCurrent()
        assertEquals(listOf(start), ticks)

        advanceTimeBy(300)
        runCurrent()
        assertEquals(listOf(start, Instant.parse("2026-12-01T12:01:00Z")), ticks)
    }

    @Test
    fun `stops ticking once the collector is gone`() = runTest {
        val ticks = mutableListOf<Instant>()
        val job = backgroundScope.launch { minuteTicks(TestClock(testScheduler, start)).collect { ticks += it } }
        runCurrent()

        job.cancel()
        advanceTimeBy(300_000)
        runCurrent()

        assertEquals(1, ticks.size)
    }
}
