package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.auth.GoTrueHandler
import com.thanhdnv.saa.auth.failWith
import com.thanhdnv.saa.auth.jsonResponse
import com.thanhdnv.saa.content.PostgrestBody
import com.thanhdnv.saa.content.PostgrestStack
import com.thanhdnv.saa.content.rawResponse
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test

class SupabaseKudosHeartRepositoryTest {
    private var stack: PostgrestStack? = null

    @After
    fun tearDown() = runBlocking { stack?.close() ?: Unit }

    private suspend fun repo(handler: GoTrueHandler): SupabaseKudosHeartRepository {
        val s = PostgrestStack(handler).also { stack = it }
        s.awaitSignedIn()
        return SupabaseKudosHeartRepository(s.postgrest)
    }

    private suspend fun add(handler: GoTrueHandler) = repo(handler).add(KUDOS_ID)

    private suspend fun remove(handler: GoTrueHandler) = repo(handler).remove(KUDOS_ID)

    private fun postgrestError(status: HttpStatusCode, code: String, message: String) =
        jsonResponse(status, """{"code":"$code","details":null,"hint":null,"message":"$message"}""")

    @Test
    fun `add posts only the kudos id, asks for no row back, and 201 is Done`() = runBlocking {
        assertSame(HeartWriteResult.Done, add(rawResponse(HttpStatusCode.Created, "", "application/json")))

        val request = stack!!.requests.single()
        assertEquals("POST", request.method.value)
        assertEquals("/rest/v1/kudos_hearts", request.url.encodedPath)
        assertEquals("Bearer ${PostgrestStack.ACCESS_TOKEN}", request.headers[HttpHeaders.Authorization])
        assertEquals("return=minimal", request.headers["Prefer"])
        // Never user_id or weight: the server owns both (RLS default + trigger). The SDK sends a one-row array.
        val body = Json.parseToJsonElement(request.body.toByteArray().decodeToString())
        assertEquals(JsonArray(listOf(JsonObject(mapOf("kudos_id" to JsonPrimitive(KUDOS_ID))))), body)
        // The SDK names the written columns from the body keys (quoted identifier): only kudos_id is written.
        assertEquals(mapOf("columns" to "\"kudos_id\""), request.url.parameters.names().associateWith { request.url.parameters[it] })
    }

    @Test
    fun `remove deletes by kudos_id only and 204 is Done`() = runBlocking {
        assertSame(HeartWriteResult.Done, remove(rawResponse(HttpStatusCode.NoContent, "", "application/json")))

        val request = stack!!.requests.single()
        assertEquals("DELETE", request.method.value)
        assertEquals("/rest/v1/kudos_hearts", request.url.encodedPath)
        assertEquals(setOf("kudos_id"), request.url.parameters.names())
        assertEquals("eq.$KUDOS_ID", request.url.parameters["kudos_id"])
        assertEquals("Bearer ${PostgrestStack.ACCESS_TOKEN}", request.headers[HttpHeaders.Authorization])
    }

    @Test
    fun `a duplicate heart (409, SQLSTATE 23505) is AlreadyHearted, not an error`() = runBlocking {
        val duplicate = postgrestError(
            HttpStatusCode.Conflict,
            "23505",
            "duplicate key value violates unique constraint \\\"kudos_hearts_pkey\\\"",
        )

        assertSame(HeartWriteResult.AlreadyHearted, add(duplicate))
    }

    @Test
    fun `self-heart (P0001), a deleted kudos (23503), a 409 without a code and server errors are Failure`() = runBlocking {
        val serverError = jsonResponse(HttpStatusCode.InternalServerError, PostgrestBody.SERVER_ERROR)
        assertSame(HeartWriteResult.Failure, add(postgrestError(HttpStatusCode.BadRequest, "P0001", "cannot heart own kudos")))
        assertSame(HeartWriteResult.Failure, add(postgrestError(HttpStatusCode.Conflict, "23503", "violates foreign key")))
        assertSame(HeartWriteResult.Failure, add(rawResponse(HttpStatusCode.Conflict, "<html/>", "text/html")))
        assertSame(HeartWriteResult.Failure, add(serverError))
        assertSame(HeartWriteResult.Failure, remove(serverError))
    }

    @Test
    fun `401 on add or remove is a plain Failure, never a session rejection (FR-604)`() = runBlocking {
        val expired = jsonResponse(HttpStatusCode.Unauthorized, PostgrestBody.JWT_EXPIRED)
        assertSame(HeartWriteResult.Failure, add(expired))
        assertSame(HeartWriteResult.Failure, remove(expired))
        assertSame(HeartWriteResult.Failure, add(rawResponse(HttpStatusCode.Unauthorized, "", "application/json")))
    }

    @Test
    fun `a network error is a Failure`() = runBlocking {
        assertSame(HeartWriteResult.Failure, add(failWith(IOException("offline"))))
        assertSame(HeartWriteResult.Failure, remove(failWith(IOException("offline"))))
    }

    @Test
    fun `cancellation is rethrown, never turned into a Failure`() = runBlocking {
        val writes = listOf<suspend (GoTrueHandler) -> HeartWriteResult>({ add(it) }, { remove(it) })
        for (write in writes) {
            try {
                val result = write(failWith(CancellationException("cancelled")))
                fail("expected CancellationException, got $result")
            } catch (e: CancellationException) {
                assertEquals("cancelled", e.message)
            }
        }
    }

    private companion object {
        const val KUDOS_ID = "6f1c2d3e-0000-4000-8000-000000000001"
    }
}
