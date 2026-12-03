package com.thanhdnv.saa.home

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.test.TestCoroutineScheduler

/** A [Clock] that reads the test scheduler: [start] plus the virtual time that has passed. */
internal class TestClock(private val scheduler: TestCoroutineScheduler, private val start: Instant) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = start.plusMillis(scheduler.currentTime)
}
