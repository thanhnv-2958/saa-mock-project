package com.thanhdnv.saa.content

import io.github.jan.supabase.exceptions.HttpRequestException
import io.ktor.client.request.HttpRequestBuilder
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test

/** Non-HTTP classification. 401 vs other HTTP statuses is proven through the real client in the repository tests. */
class LoadResultTest {
    @Test
    fun `value maps to Success`() = runBlocking {
        assertEquals(LoadResult.Success(7), loadCatching { 7 })
    }

    @Test
    fun `network, decode and validation errors map to Failure`() = runBlocking {
        assertSame(LoadResult.Failure, loadCatching<Int> { throw IOException("offline") })
        assertSame(LoadResult.Failure, loadCatching<Int> { throw HttpRequestException("timeout", HttpRequestBuilder()) })
        assertSame(LoadResult.Failure, loadCatching<Int> { throw SerializationException("bad body") })
        assertSame(LoadResult.Failure, loadCatching<Int> { throw IllegalArgumentException("blank") })
    }

    @Test
    fun `cancellation is rethrown, never swallowed`() {
        try {
            runBlocking { loadCatching<Int> { throw CancellationException("cancelled") } }
            fail("expected CancellationException")
        } catch (e: CancellationException) {
            assertEquals("cancelled", e.message)
        }
    }
}
