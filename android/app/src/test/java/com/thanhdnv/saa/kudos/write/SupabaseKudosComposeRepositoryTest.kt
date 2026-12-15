package com.thanhdnv.saa.kudos.write

import com.thanhdnv.saa.auth.GoTrueHandler
import com.thanhdnv.saa.auth.failWith
import com.thanhdnv.saa.auth.jsonResponse
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.PostgrestBody
import com.thanhdnv.saa.content.PostgrestStack
import io.github.jan.supabase.storage.storage
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import java.io.IOException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class SupabaseKudosComposeRepositoryTest {
    private var stack: PostgrestStack? = null

    @After
    fun tearDown() = runBlocking { stack?.close() ?: Unit }

    private suspend fun repo(handler: GoTrueHandler): SupabaseKudosComposeRepository {
        val s = PostgrestStack(handler).also { stack = it }
        s.awaitSignedIn()
        return SupabaseKudosComposeRepository(s.postgrest, s.client.storage, KudosImageEncoder { null })
    }

    private suspend fun lastBody(): JsonObject =
        Json.parseToJsonElement(stack!!.requests.last().body.toByteArray().decodeToString()) as JsonObject

    @Test
    fun `recipients are read from the view with only the three columns, ordered by name`() = runBlocking {
        val result = repo(
            jsonResponse(
                HttpStatusCode.OK,
                """[{"id":"r1","full_name":"Nguyễn Văn Quy","department_code":"CEVC1"},
                    {"id":"r2","full_name":"Trần Thị Bình","department_code":"OPDC"}]""",
            ),
        ).loadRecipientOptions()

        assertEquals(
            LoadResult.Success(listOf(RecipientOption("r1", "Nguyễn Văn Quy", "CEVC1"), RecipientOption("r2", "Trần Thị Bình", "OPDC"))),
            result,
        )
        val request = stack!!.requests.single()
        assertEquals("GET", request.method.value)
        assertEquals("/rest/v1/kudos_recipient_options", request.url.encodedPath)
        assertEquals("id,full_name,department_code", request.url.parameters["select"])
        assertEquals("full_name.asc.nullslast", request.url.parameters["order"]) // SDK default for Order.ASCENDING
        assertEquals("Bearer ${PostgrestStack.ACCESS_TOKEN}", request.headers[HttpHeaders.Authorization])
    }

    @Test
    fun `hashtags are read with id and name, ordered by name`() = runBlocking {
        val result = repo(jsonResponse(HttpStatusCode.OK, """[{"id":"h1","name":"Dedicated"},{"id":"h2","name":"GO FAST"}]"""))
            .loadHashtagOptions()

        assertEquals(LoadResult.Success(listOf(HashtagOption("h1", "Dedicated"), HashtagOption("h2", "GO FAST"))), result)
        val request = stack!!.requests.single()
        assertEquals("/rest/v1/hashtags", request.url.encodedPath)
        assertEquals("id,name", request.url.parameters["select"])
        assertEquals("name.asc.nullslast", request.url.parameters["order"])
    }

    @Test
    fun `an empty list is a success, not a failure`() = runBlocking {
        assertEquals(LoadResult.Success(emptyList<RecipientOption>()), repo(jsonResponse(HttpStatusCode.OK, "[]")).loadRecipientOptions())
    }

    @Test
    fun `option reads map 401 to Unauthorized and 500, offline or bad JSON to Failure`() = runBlocking {
        assertSame(LoadResult.Unauthorized, repo(jsonResponse(HttpStatusCode.Unauthorized, PostgrestBody.JWT_EXPIRED)).loadRecipientOptions())
        assertSame(LoadResult.Failure, repo(jsonResponse(HttpStatusCode.InternalServerError, PostgrestBody.SERVER_ERROR)).loadHashtagOptions())
        assertSame(LoadResult.Failure, repo(failWith(IOException("offline"))).loadRecipientOptions())
        assertSame(LoadResult.Failure, repo(jsonResponse(HttpStatusCode.OK, """[{"id":"h1"}]""")).loadHashtagOptions())
    }

    @Test
    fun `send_kudos posts exactly the seven p_ keys and returns the id`() = runBlocking {
        val result = repo(jsonResponse(HttpStatusCode.OK, "\"$KUDOS_ID\"")).sendKudos(request(anonymous = true))

        assertEquals(LoadResult.Success(KUDOS_ID), result)
        val request = stack!!.requests.single()
        assertEquals("POST", request.method.value)
        assertEquals("/rest/v1/rpc/send_kudos", request.url.encodedPath)
        assertEquals("Bearer ${PostgrestStack.ACCESS_TOKEN}", request.headers[HttpHeaders.Authorization])
        assertEquals(
            JsonObject(
                mapOf(
                    "p_id" to JsonPrimitive(KUDOS_ID),
                    "p_receiver_id" to JsonPrimitive("receiver-1"),
                    "p_title" to JsonPrimitive("Cảm ơn"),
                    "p_content" to JsonPrimitive("Làm tốt lắm"),
                    "p_hashtag_ids" to JsonArray(listOf(JsonPrimitive("h1"), JsonPrimitive("h2"))),
                    "p_is_anonymous" to JsonPrimitive(true),
                    "p_anonymous_name" to JsonPrimitive("Ẩn danh"),
                ),
            ),
            lastBody(),
        )
    }

    @Test
    fun `a non-anonymous send carries an explicit null p_anonymous_name and nothing about the sender or time`() = runBlocking {
        repo(jsonResponse(HttpStatusCode.OK, "\"$KUDOS_ID\"")).sendKudos(request(anonymous = false))

        val body = lastBody()
        assertEquals(JsonNull, body["p_anonymous_name"])
        assertEquals(false, (body["p_is_anonymous"] as JsonPrimitive).content.toBoolean())
        assertEquals(
            setOf("p_id", "p_receiver_id", "p_title", "p_content", "p_hashtag_ids", "p_is_anonymous", "p_anonymous_name"),
            body.keys,
        )
    }

    @Test
    fun `send_kudos errors classify as Failure and 401 stays Unauthorized`() = runBlocking {
        val p0001 = jsonResponse(HttpStatusCode.BadRequest, """{"code":"P0001","details":null,"hint":null,"message":"invalid_kudos"}""")
        assertSame(LoadResult.Failure, repo(p0001).sendKudos(request(anonymous = false)))
        val fk = jsonResponse(HttpStatusCode.Conflict, """{"code":"23503","details":null,"hint":null,"message":"unknown hashtag"}""")
        assertSame(LoadResult.Failure, repo(fk).sendKudos(request(anonymous = false)))
        assertSame(LoadResult.Failure, repo(failWith(IOException("offline"))).sendKudos(request(anonymous = false)))
        assertSame(LoadResult.Unauthorized, repo(jsonResponse(HttpStatusCode.Unauthorized, PostgrestBody.JWT_EXPIRED)).sendKudos(request(anonymous = false)))
    }

    private fun request(anonymous: Boolean) = SendKudosRequest(
        kudosId = KUDOS_ID,
        receiverId = "receiver-1",
        title = "Cảm ơn",
        content = "Làm tốt lắm",
        hashtagIds = listOf("h1", "h2"),
        isAnonymous = anonymous,
        anonymousName = if (anonymous) "Ẩn danh" else null,
    )

    private companion object {
        const val KUDOS_ID = "0337941b-c6c6-4f90-ac81-664ebee08431"
    }
}
