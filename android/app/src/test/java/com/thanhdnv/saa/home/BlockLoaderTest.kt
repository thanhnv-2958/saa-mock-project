package com.thanhdnv.saa.home

import com.thanhdnv.saa.content.LoadResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BlockLoaderTest {
    private val sessionReady = CompletableDeferred<Boolean>()
    private val state = MutableStateFlow<BlockState<String>>(BlockState.Idle)
    private var fetches = 0
    private var writes = 0

    @Test
    fun `the request is sent only once the session is ready`() = runTest {
        val loader = newLoader()

        loader.load()
        advanceUntilIdle()

        assertEquals("no request while the session loads", 0, fetches)
        assertEquals(BlockState.Loading, state.value)

        sessionReady.complete(true)
        advanceUntilIdle()

        assertEquals(1, fetches)
        assertEquals(BlockState.Loaded("data"), state.value)
    }

    @Test
    fun `cancelled while the session loads, it sends nothing and writes nothing`() = runTest {
        val loader = newLoader()
        loader.load()
        advanceUntilIdle()
        val writesBeforeCancel = writes

        loader.cancel()
        sessionReady.complete(true)
        advanceUntilIdle()

        assertEquals(0, fetches)
        assertEquals(writesBeforeCancel, writes)
        assertEquals(BlockState.Loading, state.value)
    }

    private fun TestScope.newLoader() = BlockLoader(
        scope = this,
        state = state,
        select = { it },
        write = { _, block ->
            writes++
            block
        },
        sessionReady = { sessionReady.await() },
        fetch = {
            fetches++
            LoadResult.Success("data")
        },
        isSessionRejected = { false },
    )
}
