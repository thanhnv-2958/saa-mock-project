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
 * cannot make it drift. Runs only while collected.
 */
internal fun minuteTicks(clock: Clock): Flow<Instant> = flow {
    while (true) {
        emit(clock.instant())
        delay(MILLIS_PER_MINUTE - Math.floorMod(clock.millis(), MILLIS_PER_MINUTE))
    }
}
