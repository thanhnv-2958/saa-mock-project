package com.thanhdnv.saa.kudos.image

import com.thanhdnv.saa.auth.AuthSessionState
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * F005 BR-018 / FR-288: every `SignedOut` (sign-out and session-expired OK both end there) clears the Kudos image cache,
 * and so does the next `SignedIn`, so a request that was still in flight at sign-out cannot leave the previous user's
 * image behind; `Rejected` (the expired dialog still showing) never does.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class KudosImageCacheSignOutResetTest {
    private val session = MutableStateFlow<AuthSessionState>(AuthSessionState.Loading)

    /** Counts clears; the first [failuresLeft] clears throw like a disk error. */
    private class FakeKudosImageCache(var failuresLeft: Int = 0) : KudosImageCache {
        var clears = 0
            private set

        override suspend fun clear() {
            clears++
            if (failuresLeft > 0) {
                failuresLeft--
                throw IOException("disk")
            }
        }
    }

    private fun TestScope.start(cache: KudosImageCache) {
        backgroundScope.launchKudosImageCacheSignOutReset(session, cache)
        runCurrent()
    }

    private fun TestScope.moveTo(state: AuthSessionState) {
        session.value = state
        runCurrent()
    }

    @Test
    fun `each sign-out and each sign-in clears the cache once`() = runTest(StandardTestDispatcher()) {
        val cache = FakeKudosImageCache()
        start(cache)

        moveTo(AuthSessionState.SignedIn("a@sun.example"))
        assertEquals(1, cache.clears)

        moveTo(AuthSessionState.SignedOut)
        assertEquals(2, cache.clears)

        moveTo(AuthSessionState.SignedIn("b@sun.example"))
        assertEquals(3, cache.clears)
        moveTo(AuthSessionState.SignedOut)
        assertEquals(4, cache.clears)
    }

    @Test
    fun `a rejected session keeps the cache until OK on the dialog ends it in SignedOut`() =
        runTest(StandardTestDispatcher()) {
            val cache = FakeKudosImageCache()
            start(cache)

            moveTo(AuthSessionState.SignedIn("a@sun.example"))
            assertEquals(1, cache.clears)
            moveTo(AuthSessionState.Rejected("a@sun.example"))
            assertEquals(1, cache.clears)

            moveTo(AuthSessionState.SignedOut)
            assertEquals(2, cache.clears)
        }

    @Test
    fun `a cold start that is already signed out clears once, also wiping images a killed process left on disk`() =
        runTest(StandardTestDispatcher()) {
            session.value = AuthSessionState.SignedOut
            val cache = FakeKudosImageCache()

            start(cache)

            assertEquals(1, cache.clears)
        }

    @Test
    fun `a failed clear is absorbed and the next transition clears again`() = runTest(StandardTestDispatcher()) {
        val cache = FakeKudosImageCache(failuresLeft = 1)
        start(cache)

        moveTo(AuthSessionState.SignedOut) // fails
        moveTo(AuthSessionState.SignedIn("a@sun.example"))

        assertEquals(2, cache.clears)
        assertEquals(0, cache.failuresLeft)
    }
}
