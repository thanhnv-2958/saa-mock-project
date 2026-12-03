package com.thanhdnv.saa.event

import com.thanhdnv.saa.auth.failWith
import com.thanhdnv.saa.auth.jsonResponse
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.LocalizedText
import com.thanhdnv.saa.content.PostgrestBody
import com.thanhdnv.saa.content.PostgrestStack
import com.thanhdnv.saa.content.rawResponse
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseEventRepositoryTest {
    private var stack: PostgrestStack? = null

    @After
    fun tearDown() = runBlocking { stack?.close() ?: Unit }

    private fun repository(handler: com.thanhdnv.saa.auth.GoTrueHandler): SupabaseEventRepository {
        val s = PostgrestStack(handler).also { stack = it }
        return SupabaseEventRepository(s.postgrest)
    }

    private suspend fun load(handler: com.thanhdnv.saa.auth.GoTrueHandler): LoadResult<EventRecord> {
        val repository = repository(handler)
        stack!!.awaitSignedIn()
        return repository.loadEvent()
    }

    private fun row(
        startTime: String = "2026-12-25T17:00:00+00:00",
        venueVn: String? = "Âu Cơ Art Center",
        venueEn: String? = "Au Co Art Center",
        venueJa: String? = null,
        noteVn: String? = "Phát trực tiếp",
        noteEn: String? = null,
        noteJa: String? = "",
    ): String {
        fun s(v: String?) = v?.let { "\"$it\"" } ?: "null"
        return """{"id":"3f1b6a52-0000-4000-8000-000000000001","start_time":"$startTime","venue_vn":${s(venueVn)},
            "venue_en":${s(venueEn)},"venue_ja":${s(venueJa)},"livestream_note_vn":${s(noteVn)},
            "livestream_note_en":${s(noteEn)},"livestream_note_ja":${s(noteJa)}}"""
    }

    private fun ok(body: String) = jsonResponse(HttpStatusCode.OK, body)

    @Test
    fun `one row maps to an EventRecord with all three languages`() = runBlocking {
        val result = load(ok("[${row()}]"))

        val record = (result as LoadResult.Success).value
        assertEquals(Instant.parse("2026-12-25T17:00:00Z"), record.startTime)
        assertEquals(LocalizedText("Âu Cơ Art Center", "Au Co Art Center", null), record.venue)
        assertEquals(LocalizedText("Phát trực tiếp", null, ""), record.livestreamNote)
    }

    @Test
    fun `timestamp offset and Z forms both parse to the same instant`() = runBlocking {
        val plus7 = (load(ok("[${row(startTime = "2026-12-26T00:00:00+07:00")}]")) as LoadResult.Success).value
        val zulu = (load(ok("[${row(startTime = "2026-12-25T17:00:00Z")}]")) as LoadResult.Success).value
        val micros = (load(ok("[${row(startTime = "2026-12-25T17:00:00.123456+00:00")}]")) as LoadResult.Success).value

        assertEquals(Instant.parse("2026-12-25T17:00:00Z"), plus7.startTime)
        assertEquals(Instant.parse("2026-12-25T17:00:00Z"), zulu.startTime)
        assertEquals(Instant.parse("2026-12-25T17:00:00.123456Z"), micros.startTime)
    }

    @Test
    fun `request reads every column, capped at two rows, with the user's token`() = runBlocking {
        load(ok("[${row()}]"))

        val request = stack!!.requests.single()
        assertEquals("/rest/v1/event", request.url.encodedPath)
        assertEquals("*", request.url.parameters["select"])
        assertEquals("2", request.url.parameters["limit"]) // 2 so a second row is detected, not hidden
        assertEquals("Bearer ${PostgrestStack.ACCESS_TOKEN}", request.headers[HttpHeaders.Authorization])
        assertEquals("GET", request.method.value)
    }

    @Test
    fun `no row is a Failure`() = runBlocking {
        assertSame(LoadResult.Failure, load(ok("[]")))
    }

    @Test
    fun `a second row is a Failure`() = runBlocking {
        assertSame(LoadResult.Failure, load(ok("[${row()},${row()}]")))
    }

    @Test
    fun `blank or null VN text is a Failure`() = runBlocking {
        assertSame(LoadResult.Failure, load(ok("[${row(venueVn = "   ")}]")))
        assertSame(LoadResult.Failure, load(ok("[${row(noteVn = "")}]")))
        assertSame(LoadResult.Failure, load(ok("[${row(venueVn = null)}]")))
    }

    @Test
    fun `a missing VN column is a Failure`() = runBlocking {
        val body = """[{"id":"x","start_time":"2026-12-25T17:00:00+00:00","livestream_note_vn":"a"}]"""
        assertSame(LoadResult.Failure, load(ok(body)))
    }

    @Test
    fun `a bad timestamp is a Failure`() = runBlocking {
        assertSame(LoadResult.Failure, load(ok("[${row(startTime = "not-a-date")}]")))
        assertSame(LoadResult.Failure, load(ok("[${row(startTime = "")}]")))
    }

    @Test
    fun `a body that is not a row array is a Failure`() = runBlocking {
        assertSame(LoadResult.Failure, load(ok("""{"unexpected":true}""")))
    }

    @Test
    fun `401 is Unauthorized`() = runBlocking {
        assertSame(LoadResult.Unauthorized, load(jsonResponse(HttpStatusCode.Unauthorized, PostgrestBody.JWT_EXPIRED)))
    }

    @Test
    fun `401 with an empty body is Unauthorized`() = runBlocking {
        assertSame(LoadResult.Unauthorized, load(rawResponse(HttpStatusCode.Unauthorized, "", "application/json")))
    }

    @Test
    fun `401 with an HTML body is Unauthorized`() = runBlocking {
        val html = "<html><body><h1>401 Unauthorized</h1></body></html>"
        assertSame(LoadResult.Unauthorized, load(rawResponse(HttpStatusCode.Unauthorized, html, "text/html")))
    }

    @Test
    fun `500, 403 and 404 are Failure, not Unauthorized`() = runBlocking {
        assertSame(LoadResult.Failure, load(jsonResponse(HttpStatusCode.InternalServerError, PostgrestBody.SERVER_ERROR)))
        assertSame(LoadResult.Failure, load(jsonResponse(HttpStatusCode.Forbidden, PostgrestBody.SERVER_ERROR)))
        assertSame(LoadResult.Failure, load(jsonResponse(HttpStatusCode.NotFound, PostgrestBody.SERVER_ERROR)))
    }

    @Test
    fun `network error is a Failure`() = runBlocking {
        assertTrue(load(failWith(IOException("offline"))) is LoadResult.Failure)
    }
}
