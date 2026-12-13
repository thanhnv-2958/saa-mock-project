package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.auth.GoTrueHandler
import com.thanhdnv.saa.auth.failWith
import com.thanhdnv.saa.auth.jsonResponse
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.LocalizedText
import com.thanhdnv.saa.content.PostgrestBody
import com.thanhdnv.saa.content.PostgrestStack
import com.thanhdnv.saa.content.rawResponse
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.io.IOException
import java.time.OffsetDateTime
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseKudosRepositoryTest {
    private var stack: PostgrestStack? = null

    @After
    fun tearDown() = runBlocking { stack?.close() ?: Unit }

    /** Answers by table or view name (last path segment); any other name fails the request. */
    private suspend fun repo(vararg routes: Pair<String, GoTrueHandler>): SupabaseKudosRepository {
        val byName = routes.toMap()
        val s = PostgrestStack { request ->
            val handler = byName[request.url.encodedPath.substringAfterLast('/')] ?: error("no route for ${request.url}")
            handler(request)
        }.also { stack = it }
        s.awaitSignedIn()
        return SupabaseKudosRepository(s.postgrest)
    }

    /** The whole decoded query of the one [method] request to [name]: an extra or missing parameter fails the test. */
    private fun query(name: String, method: HttpMethod = HttpMethod.Get): Map<String, String?> {
        val request = stack!!.requests.single { it.url.encodedPath == "/rest/v1/$name" && it.method == method }
        assertEquals("Bearer ${PostgrestStack.ACCESS_TOKEN}", request.headers[HttpHeaders.Authorization])
        return request.url.parameters.let { p -> p.names().associateWith { p[it] } }
    }

    private fun ok(body: String) = jsonResponse(HttpStatusCode.OK, body)

    private val serverError = jsonResponse(HttpStatusCode.InternalServerError, PostgrestBody.SERVER_ERROR)

    /** `kudos_feed` answers the HEAD count and the GET for the newest Kudos differently. */
    private fun headOrGet(head: GoTrueHandler, get: GoTrueHandler): GoTrueHandler =
        { request -> if (request.method == HttpMethod.Head) head(request) else get(request) }

    private fun counted(range: String?): GoTrueHandler =
        { respond("", HttpStatusCode.OK, if (range == null) headersOf() else headersOf(HttpHeaders.ContentRange, range)) }

    private fun feedRow(
        title: String? = "Cảm ơn", content: String = "Nội dung", senderName: String = "Nguyễn Văn A",
        badge: String? = "Legend Hero", hashtags: String = HASHTAGS_JSON, hearts: String = "7", createdAt: String = AT,
    ): String {
        fun s(v: String?) = v?.let { "\"$it\"" } ?: "null"
        return """{"id":"k-1","sender_id":"s-1","receiver_id":"r-1","title":${s(title)},"content":"$content",
            "created_at":"$createdAt","sender_name":"$senderName","receiver_name":"Trần Thị B","sender_department":"CECV10",
            "receiver_department":"CEVC1","sender_title_badge":${s(badge)},"receiver_title_badge":null,
            "sender_kudos_received":12,"receiver_kudos_received":50,"hashtag_ids":["h-1","h-2"],"hashtags":$hashtags,
            "hearts_count":$hearts,"hearted_by_me":true,"sent_by_me":false}"""
    }

    /** A row as the masked `kudos_feed` writes it (contract § 3): every `sender_*` column null, `is_anonymous` true. */
    private fun anonymousRow(anonymousName: String? = "Người gửi bí ẩn", senderName: String? = null, isAnonymous: Boolean = true): String {
        fun s(v: String?) = v?.let { "\"$it\"" } ?: "null"
        return """{"id":"k-1","sender_id":null,"receiver_id":"r-1","title":null,"content":"Nội dung","created_at":"$AT",
            "sender_name":${s(senderName)},"receiver_name":"Trần Thị B","sender_department":null,"receiver_department":"CEVC1",
            "sender_title_badge":null,"receiver_title_badge":null,"sender_kudos_received":null,"receiver_kudos_received":50,
            "hashtags":[],"hearts_count":0,"hearted_by_me":false,"sent_by_me":true,
            "is_anonymous":$isAnonymous,"anonymous_name":${s(anonymousName)}}"""
    }

    private val record = KudosRecord(
        "k-1", KudosPerson("s-1", "Nguyễn Văn A", "CECV10", "Legend Hero", 12), KudosPerson("r-1", "Trần Thị B", "CEVC1", null, 50),
        "Cảm ơn", "Nội dung", OffsetDateTime.parse(AT), listOf(Hashtag("h-1", "Dedicated"), Hashtag("h-2", "Inspiring")),
        heartsCount = 7, heartedByMe = true, sentByMe = false,
    )

    @Test
    fun `highlight and all kudos read the explicit feed columns, ordered and limited in the query, unfiltered`() = runBlocking {
        assertEquals(LoadResult.Success(listOf(record)), repo("kudos_feed" to ok("[${feedRow()}]")).loadHighlight(KudosFilter()))
        // `.nullslast` is the SDK's default suffix; none of these columns is null in the view.
        val byHearts = "hearts_count.desc.nullslast,created_at.desc.nullslast,id.asc.nullslast"
        assertEquals(mapOf("select" to FEED_SELECT, "order" to byHearts, "limit" to "5"), query("kudos_feed"))

        assertEquals(LoadResult.Success(listOf(record)), repo("kudos_feed" to ok("[${feedRow()}]")).loadAllKudos(KudosFilter()))
        val newest = "created_at.desc.nullslast,id.asc.nullslast"
        assertEquals(mapOf("select" to FEED_SELECT, "order" to newest, "limit" to "3"), query("kudos_feed"))
    }

    @Test
    fun `filters add cs on hashtag_ids and eq on receiver_department only when set, both together for AND`() = runBlocking {
        val hashtag = mapOf("hashtag_ids" to "cs.{$HASHTAG}")
        val department = mapOf("receiver_department" to "eq.CEVC1")
        val cases = listOf(
            KudosFilter(hashtagId = HASHTAG) to hashtag,
            KudosFilter(department = "CEVC1") to department,
            KudosFilter(HASHTAG, "CEVC1") to hashtag + department,
        )
        val loads = listOf<suspend SupabaseKudosRepository.(KudosFilter) -> Unit>({ loadHighlight(it) }, { loadAllKudos(it) })
        for (load in loads) {
            for ((filter, expected) in cases) {
                repo("kudos_feed" to ok("[]")).load(filter)
                assertEquals(expected, query("kudos_feed") - setOf("select", "order", "limit"))
            }
        }
        // V2: the uuid[] literal travels percent-encoded in the query string.
        assertTrue(stack!!.requests.single().url.encodedQuery.contains("hashtag_ids=cs.%7B$HASHTAG%7D"))
    }

    @Test
    fun `one-row read filters by id only, a missing row is Success(null) and two rows are a Failure`() = runBlocking {
        assertEquals(LoadResult.Success(record), repo("kudos_feed" to ok("[${feedRow()}]")).loadKudos("k-1"))
        assertEquals(mapOf("select" to FEED_SELECT, "id" to "eq.k-1"), query("kudos_feed"))
        assertEquals(LoadResult.Success(null), repo("kudos_feed" to ok("[]")).loadKudos("k-1"))
        assertSame(LoadResult.Failure, repo("kudos_feed" to ok("[${feedRow()},${feedRow()}]")).loadKudos("k-1"))
    }

    @Test
    fun `null or blank title and badge read as null, an empty or null hashtag list reads as none`() = runBlocking {
        val rows = "[${feedRow(title = null, badge = null, hashtags = "[]")},${feedRow(title = " ", badge = " ", hashtags = "null")}]"

        val records = (repo("kudos_feed" to ok(rows)).loadAllKudos(KudosFilter()) as LoadResult.Success).value

        val bare = record.copy(title = null, sender = record.sender!!.copy(titleBadge = null), hashtags = emptyList())
        assertEquals(listOf(bare, bare), records)
    }

    @Test
    fun `an anonymous row has no sender and carries the pseudonym, a normal row ignores a stray anonymous name`() = runBlocking {
        val rows = "[${anonymousRow()},${feedRow().replace("\"sent_by_me\":false", "\"sent_by_me\":false,\"is_anonymous\":false,\"anonymous_name\":\"x\"")}]"

        val records = (repo("kudos_feed" to ok(rows)).loadAllKudos(KudosFilter()) as LoadResult.Success).value

        val anonymous = records.first()
        assertNull(anonymous.sender)
        assertTrue(anonymous.isAnonymous)
        assertEquals("Người gửi bí ẩn", anonymous.anonymousName)
        assertEquals("Trần Thị B", anonymous.receiver.name)
        assertEquals(0, anonymous.heartsCount)
        assertTrue(anonymous.sentByMe)
        assertFalse(records.last().isAnonymous)
        assertEquals(record.sender, records.last().sender)
    }

    @Test
    fun `an anonymous row with a sender column, a blank or missing pseudonym, or a normal row without a sender fails the whole load`() = runBlocking {
        val badRows = listOf(
            anonymousRow(senderName = "Nguyễn Văn A"), anonymousRow(anonymousName = " "), anonymousRow(anonymousName = null),
            anonymousRow(anonymousName = null, isAnonymous = false),
            anonymousRow(anonymousName = "Ẩn danh").replace("\"sender_id\":null", "\"sender_id\":\"s-1\""),
        )
        for (bad in badRows) {
            assertSame(bad, LoadResult.Failure, repo("kudos_feed" to ok("[${feedRow()},$bad]")).loadHighlight(KudosFilter()))
        }
    }

    @Test
    fun `a blank required text, a negative count, a bad timestamp or a missing column fails the whole load`() = runBlocking {
        val badRows = listOf(
            feedRow(senderName = " "), feedRow(content = ""), feedRow(hashtags = """[{"id":"h-1","name":" "}]"""),
            feedRow(hearts = "-1"), feedRow(hearts = "null"), feedRow(createdAt = "yesterday"),
            feedRow().replace(""""receiver_department":"CEVC1",""", ""),
        )
        for (bad in badRows) {
            assertSame(bad, LoadResult.Failure, repo("kudos_feed" to ok("[${feedRow()},$bad]")).loadHighlight(KudosFilter()))
        }
    }

    @Test
    fun `spotlight counts kudos_feed by HEAD with count=exact, then reads 100 receivers and the newest kudos`() = runBlocking {
        val names = """[{"receiver_id":"r-2","receiver_name":"Lê C"},{"receiver_id":"r-1","receiver_name":"Trần Thị B"}]"""
        val newest = ok("""[{"created_at":"$AT","receiver_name":"Trần Thị B"}]""")
        val repository = repo("kudos_feed" to headOrGet(counted("0-387/388"), newest), "kudos_spotlight_receivers" to ok(names))

        val receivers = listOf(SpotlightReceiver("r-2", "Lê C"), SpotlightReceiver("r-1", "Trần Thị B"))
        val expected = SpotlightData(388, receivers, LatestKudos(OffsetDateTime.parse(AT), "Trần Thị B"))
        assertEquals(LoadResult.Success(expected), repository.loadSpotlight())
        assertEquals(mapOf("select" to "id"), query("kudos_feed", HttpMethod.Head))
        val prefer = stack!!.requests.single { it.method == HttpMethod.Head }.headers["Prefer"].orEmpty()
        assertTrue(prefer, "count=exact" in prefer)
        val byRecency = mapOf("select" to "receiver_id,receiver_name", "order" to "last_kudos_at.desc.nullslast", "limit" to "100")
        assertEquals(byRecency, query("kudos_spotlight_receivers"))
        val latest = mapOf("select" to "created_at,receiver_name", "order" to "created_at.desc.nullslast", "limit" to "1")
        assertEquals(latest, query("kudos_feed"))
    }

    @Test
    fun `spotlight with no kudos is zero, no names and no latest line, a missing count or one failed read fails it`() = runBlocking {
        suspend fun spotlight(count: GoTrueHandler, receivers: GoTrueHandler = ok("[]")) =
            repo("kudos_feed" to headOrGet(count, ok("[]")), "kudos_spotlight_receivers" to receivers).loadSpotlight()

        assertEquals(LoadResult.Success(SpotlightData(0, emptyList(), null)), spotlight(counted("*/0")))
        assertSame(LoadResult.Failure, spotlight(counted(null)))
        assertSame(LoadResult.Failure, spotlight(counted("*/388"), serverError))
        assertSame(LoadResult.Unauthorized, spotlight(rawResponse(HttpStatusCode.Unauthorized, "", "application/json")))
    }

    @Test
    fun `stats read the caller's single row and the 10 newest opened gifts`() = runBlocking {
        val repository = repo("kudos_my_stats" to ok("[${stats(12, 3, 9, 2, 1, true)}]"), "kudos_recent_gifts" to ok("[${gift()}]"))

        val gifts = listOf(RecentGift(OffsetDateTime.parse(AT), "Lê C", LocalizedText("Áo", "Shirt", null)))
        assertEquals(LoadResult.Success(KudosStatsData(MyKudosStats(12, 3, 9, 2, 1, true), gifts)), repository.loadStats())
        val statsColumns = "kudos_received,kudos_sent,hearts_received,boxes_opened,boxes_unopened,is_special_day"
        assertEquals(mapOf("select" to statsColumns), query("kudos_my_stats"))
        val giftColumns = "opened_at,gift_name_vn,gift_name_en,gift_name_ja,sunner_name"
        assertEquals(mapOf("select" to giftColumns, "order" to "opened_at.desc.nullslast", "limit" to "10"), query("kudos_recent_gifts"))
    }

    @Test
    fun `a zero stats row is Success, no row, a negative count, a blank VN gift name or a failed read is a Failure`() = runBlocking {
        suspend fun load(stats: String, gifts: GoTrueHandler = ok("[]")) =
            repo("kudos_my_stats" to ok(stats), "kudos_recent_gifts" to gifts).loadStats()
        val zeros = "[${stats(0, 0, 0, 0, 0, false)}]"

        assertEquals(LoadResult.Success(KudosStatsData(MyKudosStats(0, 0, 0, 0, 0, false), emptyList())), load(zeros))
        assertSame(LoadResult.Failure, load("[]"))
        assertSame(LoadResult.Failure, load("[${stats(0, -1, 0, 0, 0, false)}]"))
        assertSame(LoadResult.Failure, load(zeros, ok("[${gift(vn = " ")}]")))
        assertSame(LoadResult.Failure, load(zeros, serverError))
    }

    @Test
    fun `filter options read hashtags by name and department codes in order, a blank code fails them`() = runBlocking {
        val departments = """[{"department_code":"CECV10"},{"department_code":"CEVC1"}]"""
        val repository = repo("hashtags" to ok(HASHTAGS_JSON), "kudos_filter_departments" to ok(departments))

        val expected = FilterOptions(listOf(Hashtag("h-1", "Dedicated"), Hashtag("h-2", "Inspiring")), listOf("CECV10", "CEVC1"))
        assertEquals(LoadResult.Success(expected), repository.loadFilterOptions())
        assertEquals(mapOf("select" to "id,name", "order" to "name.asc.nullslast"), query("hashtags"))
        val byCode = mapOf("select" to "department_code", "order" to "department_code.asc.nullslast")
        assertEquals(byCode, query("kudos_filter_departments"))
        val blank = repo("hashtags" to ok("[]"), "kudos_filter_departments" to ok("""[{"department_code":" "}]"""))
        assertSame(LoadResult.Failure, blank.loadFilterOptions())
    }

    @Test
    fun `401 is Unauthorized on every read, 403, 500, a non-array body and a network error are Failure`() = runBlocking {
        val expired = jsonResponse(HttpStatusCode.Unauthorized, PostgrestBody.JWT_EXPIRED)
        suspend fun highlight(handler: GoTrueHandler) = repo("kudos_feed" to handler).loadHighlight(KudosFilter())

        assertSame(LoadResult.Unauthorized, highlight(expired))
        assertSame(LoadResult.Unauthorized, highlight(rawResponse(HttpStatusCode.Unauthorized, "", "application/json")))
        assertSame(LoadResult.Unauthorized, repo("kudos_feed" to expired).loadAllKudos(KudosFilter()))
        assertSame(LoadResult.Unauthorized, repo("kudos_feed" to expired).loadKudos("k-1"))
        assertSame(LoadResult.Unauthorized, repo("kudos_my_stats" to expired).loadStats())
        assertSame(LoadResult.Unauthorized, repo("hashtags" to expired).loadFilterOptions())
        assertSame(LoadResult.Failure, highlight(jsonResponse(HttpStatusCode.Forbidden, PostgrestBody.SERVER_ERROR)))
        assertSame(LoadResult.Failure, highlight(serverError))
        assertSame(LoadResult.Failure, highlight(ok("""{"unexpected":true}""")))
        assertSame(LoadResult.Failure, highlight(failWith(IOException("offline"))))
    }

    private fun stats(received: Int, sent: Int, hearts: Int, opened: Int, unopened: Int, special: Boolean) =
        """{"kudos_received":$received,"kudos_sent":$sent,"hearts_received":$hearts,"boxes_opened":$opened,
            "boxes_unopened":$unopened,"is_special_day":$special}"""

    private fun gift(vn: String = "Áo") =
        """{"opened_at":"$AT","gift_name_vn":"$vn","gift_name_en":"Shirt","gift_name_ja":null,"sunner_name":"Lê C"}"""

    private companion object {
        const val AT = "2026-12-09T08:30:00.123456+00:00"
        const val HASHTAG = "0b5e8f2a-0000-4000-8000-000000000001"
        const val HASHTAGS_JSON = """[{"id":"h-1","name":"Dedicated"},{"id":"h-2","name":"Inspiring"}]"""
        const val FEED_SELECT = "id,sender_id,receiver_id,title,content,created_at,sender_name,receiver_name," +
            "sender_department,receiver_department,sender_title_badge,receiver_title_badge,sender_kudos_received," +
            "receiver_kudos_received,hashtags,hearts_count,hearted_by_me,sent_by_me,is_anonymous,anonymous_name"
    }
}
