package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.auth.GoTrueHandler
import com.thanhdnv.saa.auth.failWith
import com.thanhdnv.saa.auth.jsonResponse
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.PostgrestBody
import com.thanhdnv.saa.content.PostgrestStack
import com.thanhdnv.saa.content.rawResponse
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import java.io.IOException
import java.time.OffsetDateTime
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** SC-009 client side: the keyset page query of the All Kudos screen (F005 A18, ALG-004, INT-001, RISK-09). */
class SupabaseKudosRepositoryAllKudosPageTest {
    private var stack: PostgrestStack? = null

    @After
    fun tearDown() = runBlocking { stack?.close() ?: Unit }

    private suspend fun repo(handler: GoTrueHandler): SupabaseKudosRepository {
        val s = PostgrestStack(handler).also { stack = it }
        s.awaitSignedIn()
        return SupabaseKudosRepository(s.postgrest)
    }

    private fun ok(body: String) = jsonResponse(HttpStatusCode.OK, body)

    private fun request() = stack!!.requests.single().also {
        assertEquals("/rest/v1/kudos_feed", it.url.encodedPath)
        assertEquals("Bearer ${PostgrestStack.ACCESS_TOKEN}", it.headers[HttpHeaders.Authorization])
    }

    /** The whole decoded query: an extra or missing parameter fails the test. */
    private fun query(): Map<String, String?> = request().url.parameters.let { p -> p.names().associateWith { p[it] } }

    private fun row(id: String, createdAt: String) =
        """{"id":"$id","sender_id":"s-1","receiver_id":"r-1","title":null,"content":"Nội dung","created_at":"$createdAt",
            "sender_name":"Nguyễn Văn A","receiver_name":"Trần Thị B","sender_department":"CECV10","receiver_department":"CEVC1",
            "sender_title_badge":null,"receiver_title_badge":null,"sender_kudos_received":12,"receiver_kudos_received":50,
            "hashtags":[],"hearts_count":1,"hearted_by_me":false,"sent_by_me":false}"""

    private fun cursorQuery(createdAt: String, id: String = ID) =
        """(created_at.lt."$createdAt",and(created_at.eq."$createdAt",id.gt.$id))"""

    @Test
    fun `first page orders newest first then id, limits to 10 and carries no filter`() = runBlocking {
        val result = repo(ok("[${row("k-1", "2026-12-09T08:30:00.123456+00:00")},${row("k-2", "2026-12-09T08:30:00.123456+00:00")}]"))
            .loadAllKudosPage(null)

        assertEquals(listOf("k-1", "k-2"), (result as LoadResult.Success).value.map { it.id })
        val newest = "created_at.desc.nullslast,id.asc.nullslast"
        assertEquals(mapOf("select" to FEED_SELECT, "order" to newest, "limit" to "10"), query())
        assertEquals(10, ALL_KUDOS_PAGE_SIZE)
    }

    @Test
    fun `cursor page filters strictly after the cursor, the time printed in UTC with Z and 6 fraction digits`() = runBlocking {
        val cursor = KudosPageCursor(OffsetDateTime.parse("2025-10-30T10:00:00.123456+07:00"), ID)

        repo(ok("[]")).loadAllKudosPage(cursor)

        val expected = mapOf(
            "select" to FEED_SELECT,
            "order" to "created_at.desc.nullslast,id.asc.nullslast",
            "limit" to "10",
            // Redundant start bound: lets Postgres use kudos_created_at_id_idx; the OR alone cannot.
            "created_at" to "lte.2025-10-30T03:00:00.123456Z",
            "or" to cursorQuery("2025-10-30T03:00:00.123456Z"),
        )
        assertEquals(expected, query())
        // RISK-09: a `+` would travel as a space; the offset must be Z.
        val encoded = request().url.encodedQuery
        assertFalse(encoded, "+00:00" in encoded || "%2B" in encoded)
        assertTrue(encoded, "Z" in encoded)
    }

    @Test
    fun `a whole-second cursor still prints six fraction digits`() = runBlocking {
        val cursor = KudosPageCursor(OffsetDateTime.parse("2025-10-30T03:00:00Z"), ID)

        repo(ok("[]")).loadAllKudosPage(cursor)

        assertEquals(cursorQuery("2025-10-30T03:00:00.000000Z"), query()["or"])
    }

    @Test
    fun `an empty page is Success(empty)`() = runBlocking {
        assertEquals(LoadResult.Success(emptyList<KudosRecord>()), repo(ok("[]")).loadAllKudosPage(null))
    }

    @Test
    fun `401 is Unauthorized, other errors, a non-array body and a network error are Failure`() = runBlocking {
        suspend fun load(handler: GoTrueHandler) = repo(handler).loadAllKudosPage(null)

        assertSame(LoadResult.Unauthorized, load(jsonResponse(HttpStatusCode.Unauthorized, PostgrestBody.JWT_EXPIRED)))
        assertSame(LoadResult.Unauthorized, load(rawResponse(HttpStatusCode.Unauthorized, "", "application/json")))
        assertSame(LoadResult.Failure, load(jsonResponse(HttpStatusCode.InternalServerError, PostgrestBody.SERVER_ERROR)))
        assertSame(LoadResult.Failure, load(ok("""{"unexpected":true}""")))
        assertSame(LoadResult.Failure, load(failWith(IOException("offline"))))
    }

    @Test
    fun `an invalid row fails the whole page`() = runBlocking {
        val bad = row("k-2", "yesterday")
        assertSame(LoadResult.Failure, repo(ok("[${row("k-1", "2026-12-09T08:30:00+00:00")},$bad]")).loadAllKudosPage(null))
    }

    private companion object {
        const val ID = "0b5e8f2a-0000-4000-8000-000000000001"
        const val FEED_SELECT = "id,sender_id,receiver_id,title,content,created_at,sender_name,receiver_name," +
            "sender_department,receiver_department,sender_title_badge,receiver_title_badge,sender_kudos_received," +
            "receiver_kudos_received,hashtags,hearts_count,hearted_by_me,sent_by_me,is_anonymous,anonymous_name"
    }
}
