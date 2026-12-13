package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.auth.GoTrueHandler
import com.thanhdnv.saa.auth.jsonResponse
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.PostgrestBody
import com.thanhdnv.saa.content.PostgrestStack
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import java.time.OffsetDateTime
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/** SC-016 repository part (F005 A23, INT-001): one Kudos by id from `kudos_feed`, then its images from `kudos_images`. */
class SupabaseKudosRepositoryKudoDetailTest {
    private var stack: PostgrestStack? = null

    @After
    fun tearDown() = runBlocking { stack?.close() ?: Unit }

    private suspend fun repo(feed: GoTrueHandler, images: GoTrueHandler = ok("[]")): SupabaseKudosRepository {
        val s = PostgrestStack { request ->
            when (request.url.encodedPath.substringAfterLast('/')) {
                "kudos_feed" -> feed(request)
                "kudos_images" -> images(request)
                else -> error("no route for ${request.url}")
            }
        }.also { stack = it }
        s.awaitSignedIn()
        return SupabaseKudosRepository(s.postgrest)
    }

    /** The whole decoded query of the one request to [name]: an extra or missing parameter fails the test. */
    private fun query(name: String): Map<String, String?> {
        val request = stack!!.requests.single { it.url.encodedPath == "/rest/v1/$name" }
        assertEquals("Bearer ${PostgrestStack.ACCESS_TOKEN}", request.headers[HttpHeaders.Authorization])
        return request.url.parameters.let { p -> p.names().associateWith { p[it] } }
    }

    private fun ok(body: String) = jsonResponse(HttpStatusCode.OK, body)

    private val serverError = jsonResponse(HttpStatusCode.InternalServerError, PostgrestBody.SERVER_ERROR)

    private val expired = jsonResponse(HttpStatusCode.Unauthorized, PostgrestBody.JWT_EXPIRED)

    private fun feedRow() =
        """{"id":"k-1","sender_id":"s-1","receiver_id":"r-1","title":"Cảm ơn","content":"Nội dung","created_at":"$AT",
            "sender_name":"Nguyễn Văn A","receiver_name":"Trần Thị B","sender_department":"CECV10","receiver_department":"CEVC1",
            "sender_title_badge":"Legend Hero","receiver_title_badge":null,"sender_kudos_received":12,"receiver_kudos_received":50,
            "hashtags":[],"hearts_count":7,"hearted_by_me":true,"sent_by_me":false,"is_anonymous":false,"anonymous_name":null}"""

    private fun image(position: Int, path: String = "k-1/$position.jpg") = """{"position":$position,"storage_path":"$path"}"""

    private val record = KudosRecord(
        "k-1", KudosPerson("s-1", "Nguyễn Văn A", "CECV10", "Legend Hero", 12), KudosPerson("r-1", "Trần Thị B", "CEVC1", null, 50),
        "Cảm ơn", "Nội dung", OffsetDateTime.parse(AT), emptyList(), heartsCount = 7, heartedByMe = true, sentByMe = false,
    )

    @Test
    fun `a found kudos comes with 0, 1 or 5 images in position order`() = runBlocking {
        for (count in listOf(0, 1, 5)) {
            val rows = (1..count).joinToString(",", "[", "]") { image(it) }
            val expected = KudoDetailData(record, (1..count).map { KudoImage(it, "k-1/$it.jpg") })

            assertEquals(LoadResult.Success<KudoDetailData?>(expected), repo(ok("[${feedRow()}]"), ok(rows)).loadKudoDetail("k-1"))
            tearDown()
        }
    }

    @Test
    fun `reads the feed row by id with the feed columns, then the images by kudos id, by position, at most 5`() = runBlocking {
        repo(ok("[${feedRow()}]"), ok("[${image(1)}]")).loadKudoDetail("k-1")

        assertEquals(mapOf("select" to FEED_SELECT, "id" to "eq.k-1"), query("kudos_feed"))
        val byPosition = mapOf("select" to "position,storage_path", "kudos_id" to "eq.k-1", "order" to "position.asc.nullslast", "limit" to "5")
        assertEquals(byPosition, query("kudos_images"))
        assertEquals(5, KUDO_IMAGES_MAX)
    }

    @Test
    fun `a missing kudos is Success(null) after exactly one request`() = runBlocking {
        val result = repo(ok("[]")).loadKudoDetail("k-1")

        assertEquals(LoadResult.Success<KudoDetailData?>(null), result)
        assertNull((result as LoadResult.Success).value)
        assertEquals(1, stack!!.requests.size)
    }

    @Test
    fun `two feed rows for one id, a failed or invalid read on either side is a Failure`() = runBlocking {
        assertSame(LoadResult.Failure, repo(ok("[${feedRow()},${feedRow()}]")).loadKudoDetail("k-1"))
        assertSame(LoadResult.Failure, repo(serverError).loadKudoDetail("k-1"))
        assertSame(LoadResult.Failure, repo(ok("[${feedRow()}]"), serverError).loadKudoDetail("k-1"))
        val badImages = listOf(image(1, path = " "), image(0), image(6), """{"position":1}""", """{"unexpected":true}""")
        for (bad in badImages) {
            assertSame(bad, LoadResult.Failure, repo(ok("[${feedRow()}]"), ok("[${image(2)},$bad]")).loadKudoDetail("k-1"))
        }
    }

    @Test
    fun `401 on the feed read or on the images read is Unauthorized`() = runBlocking {
        assertSame(LoadResult.Unauthorized, repo(expired).loadKudoDetail("k-1"))
        assertSame(LoadResult.Unauthorized, repo(ok("[${feedRow()}]"), expired).loadKudoDetail("k-1"))
    }

    private companion object {
        const val AT = "2026-12-09T08:30:00.123456+00:00"
        const val FEED_SELECT = "id,sender_id,receiver_id,title,content,created_at,sender_name,receiver_name," +
            "sender_department,receiver_department,sender_title_badge,receiver_title_badge,sender_kudos_received," +
            "receiver_kudos_received,hashtags,hearts_count,hearted_by_me,sent_by_me,is_anonymous,anonymous_name"
    }
}
