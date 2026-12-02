package com.thanhdnv.saa.home

import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
internal class HomeViewModelNowTest : HomeViewModelTestBase() {
    private val start = Instant.parse("2026-12-01T12:00:20Z")

    @Test
    fun `now follows the injected clock to each minute boundary while collected`() = runTest(dispatcher) {
        val vm = newViewModel(TestClock(testScheduler, start))
        val seen = mutableListOf<Instant>()
        vm.now.onEach { seen += it }.launchIn(backgroundScope)
        runCurrent()
        assertEquals(start, vm.now.value)

        advanceTimeBy(40_000)
        runCurrent()

        assertEquals(Instant.parse("2026-12-01T12:01:00Z"), vm.now.value)
        assertEquals(Instant.parse("2026-12-01T12:01:00Z"), seen.last())
    }
}
