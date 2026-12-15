package com.thanhdnv.saa.kudos.write

import com.thanhdnv.saa.auth.jsonResponse
import com.thanhdnv.saa.content.PostgrestStack
import io.github.jan.supabase.storage.storage
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** ALG-005 over a scripted Storage + PostgREST: order, paths, partial failure, the single record call. */
class SupabaseKudosComposeUploadTest {
    private var stack: PostgrestStack? = null

    @After
    fun tearDown() = runBlocking { stack?.close() ?: Unit }

    private val encoded = mapOf("content://a" to byteArrayOf(1), "content://b" to byteArrayOf(2), "content://c" to byteArrayOf(3))

    /** [failUploadPaths]: object names whose upload answers 400 (Storage reports refusals as 400 + body status). */
    private suspend fun repo(
        failUploadPaths: Set<String> = emptySet(),
        recordStatus: HttpStatusCode = HttpStatusCode.NoContent,
        encoder: KudosImageEncoder = KudosImageEncoder { encoded[it] },
    ): SupabaseKudosComposeRepository {
        val s = PostgrestStack { request ->
            val path = request.url.encodedPath
            when {
                path.startsWith(UPLOAD_PREFIX) ->
                    if (path.removePrefix(UPLOAD_PREFIX) in failUploadPaths) {
                        jsonResponse(HttpStatusCode.BadRequest, """{"statusCode":"409","error":"Duplicate"}""")(request)
                    } else {
                        jsonResponse(HttpStatusCode.OK, """{"Key":"kudos-images/x","Id":"1"}""")(request)
                    }
                else -> jsonResponse(recordStatus, if (recordStatus == HttpStatusCode.NoContent) "" else """{"code":"P0001","message":"invalid_image_path"}""")(request)
            }
        }.also { stack = it }
        s.awaitSignedIn()
        return SupabaseKudosComposeRepository(s.postgrest, s.client.storage, encoder)
    }

    private val uploads: List<HttpRequestData> get() = stack!!.requests.filter { it.url.encodedPath.startsWith(UPLOAD_PREFIX) }
    private val records: List<HttpRequestData> get() = stack!!.requests.filter { it.url.encodedPath == RECORD_PATH }

    private suspend fun recordedPaths(): List<String> {
        val body = Json.parseToJsonElement(records.single().body.toByteArray().decodeToString()) as JsonObject
        assertEquals(KUDOS_ID, (body["p_kudos_id"] as JsonPrimitive).content)
        assertEquals(setOf("p_kudos_id", "p_storage_paths"), body.keys)
        return (body["p_storage_paths"] as JsonArray).map { (it as JsonPrimitive).content }
    }

    @Test
    fun `three images upload in order as image-jpeg without upsert, then one record call, zero failed`() = runBlocking {
        val failed = repo().uploadImages(KUDOS_ID, URIS)

        assertEquals(0, failed)
        assertEquals(listOf("$KUDOS_ID/1.jpg", "$KUDOS_ID/2.jpg", "$KUDOS_ID/3.jpg"), uploads.map { it.url.encodedPath.removePrefix(UPLOAD_PREFIX) })
        uploads.forEachIndexed { i, request ->
            assertEquals("POST", request.method.value)
            assertEquals("image/jpeg", request.body.contentType?.withoutParameters()?.toString())
            assertNotEquals("true", request.headers["x-upsert"])
            assertEquals("Bearer ${PostgrestStack.ACCESS_TOKEN}", request.headers[HttpHeaders.Authorization])
            assertEquals((i + 1).toByte(), request.body.toByteArray().single())
        }
        assertEquals(listOf("$KUDOS_ID/1.jpg", "$KUDOS_ID/2.jpg", "$KUDOS_ID/3.jpg"), recordedPaths())
        // Sequential: every upload precedes the record call.
        assertEquals(RECORD_PATH, stack!!.requests.last().url.encodedPath)
    }

    @Test
    fun `an upload that fails counts once and the others are still recorded at their own positions`() = runBlocking {
        val failed = repo(failUploadPaths = setOf("$KUDOS_ID/2.jpg")).uploadImages(KUDOS_ID, URIS)

        assertEquals(1, failed)
        assertEquals(listOf("$KUDOS_ID/1.jpg", "$KUDOS_ID/3.jpg"), recordedPaths())
    }

    @Test
    fun `an undecodable image counts as failed, keeps its position free, and is never uploaded`() = runBlocking {
        val failed = repo(encoder = { if (it == "content://a") null else encoded[it] }).uploadImages(KUDOS_ID, URIS)

        assertEquals(1, failed)
        assertEquals(listOf("$KUDOS_ID/2.jpg", "$KUDOS_ID/3.jpg"), uploads.map { it.url.encodedPath.removePrefix(UPLOAD_PREFIX) })
        assertEquals(listOf("$KUDOS_ID/2.jpg", "$KUDOS_ID/3.jpg"), recordedPaths())
    }

    @Test
    fun `an encoder that throws counts as failed instead of escaping`() = runBlocking {
        val failed = repo(encoder = { error("boom") }).uploadImages(KUDOS_ID, listOf("content://a"))

        assertEquals(1, failed)
        assertTrue(uploads.isEmpty())
        assertTrue(records.isEmpty())
    }

    @Test
    fun `every upload failing skips the record call and reports all`() = runBlocking {
        val failed = repo(failUploadPaths = setOf("$KUDOS_ID/1.jpg", "$KUDOS_ID/2.jpg", "$KUDOS_ID/3.jpg")).uploadImages(KUDOS_ID, URIS)

        assertEquals(3, failed)
        assertTrue(records.isEmpty())
    }

    @Test
    fun `a failed record call turns every uploaded image into a failed one`() = runBlocking {
        val failed = repo(recordStatus = HttpStatusCode.BadRequest).uploadImages(KUDOS_ID, URIS)

        assertEquals(3, failed)
        assertEquals(3, uploads.size)
        assertEquals(1, records.size)
    }

    @Test
    fun `no images means no calls and zero failed`() = runBlocking {
        assertEquals(0, repo().uploadImages(KUDOS_ID, emptyList()))
        assertTrue(stack!!.requests.isEmpty())
    }

    @Test
    fun `cancellation while encoding propagates and nothing is recorded`() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val repo = repo(encoder = { started.complete(Unit); kotlinx.coroutines.awaitCancellation() })
        var caught: Throwable? = null
        val job = launch {
            try {
                repo.uploadImages(KUDOS_ID, URIS)
            } catch (e: CancellationException) {
                caught = e
                throw e
            }
        }
        started.await()
        yield()
        job.cancel()
        job.join()

        assertTrue(caught is CancellationException)
        assertTrue(records.isEmpty())
    }

    private companion object {
        const val KUDOS_ID = "0337941b-c6c6-4f90-ac81-664ebee08431"
        const val UPLOAD_PREFIX = "/storage/v1/object/kudos-images/"
        const val RECORD_PATH = "/rest/v1/rpc/record_kudos_images"
        val URIS = listOf("content://a", "content://b", "content://c")
    }
}
