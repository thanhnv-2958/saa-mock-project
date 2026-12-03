package com.thanhdnv.saa.home

import java.time.Clock
import java.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val MILLIS_PER_MINUTE = 60_000L

/**
 * Emits the current instant at once, then again at every minute boundary of [clock] (the countdown only shows whole
 * minutes). The wait is measured from the clock after each emission, so a slow collector or a device clock change
 * cannot make it drift. [delay] counts uptime while the wall clock may lag, so a wake-up before the boundary waits for
 * the rest instead of emitting a minute early. Runs only while collected.
 */
internal fun minuteTicks(clock: Clock): Flow<Instant> = flow {
    while (true) {
        emit(clock.instant())
        val now = clock.millis()
        val boundary = now + MILLIS_PER_MINUTE - Math.floorMod(now, MILLIS_PER_MINUTE)
        delay(boundary - now)
        // Only a small lag is waited out; a clock set back by hours must not stall the ticker, it just re-emits.
        var remaining = boundary - clock.millis()
        while (remaining in 1..MILLIS_PER_MINUTE) {
            delay(remaining)
            remaining = boundary - clock.millis()
        }
    }
}
