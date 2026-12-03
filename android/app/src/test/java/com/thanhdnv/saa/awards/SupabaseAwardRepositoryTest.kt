package com.thanhdnv.saa.awards

import com.thanhdnv.saa.auth.GoTrueHandler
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
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class SupabaseAwardRepositoryTest {
    private var stack: PostgrestStack? = null

    @After
    fun tearDown() = runBlocking { stack?.close() ?: Unit }

    private suspend fun load(handler: GoTrueHandler): LoadResult<List<AwardRecord>> {
        val s = PostgrestStack(handler).also { stack = it }
        s.awaitSignedIn()
        return SupabaseAwardRepository(s.postgrest).loadAwards()
    }

    private fun row(
        key: String? = "top_talent",
        nameVn: String? = "Top Talent",
        nameEn: String? = null,
        descVn: String? = "Mô tả",
        descEn: String? = "Description",
        descJa: String? = "  ",
        sortOrder: Int = 1,
    ): String {
        fun s(v: String?) = v?.let { "\"$it\"" } ?: "null"
        return """{"id":"3f1b6a52-0000-4000-8000-00000000000$sortOrder","sort_order":$sortOrder,"image_key":${s(key)},
            "name_vn":${s(nameVn)},"name_en":${s(nameEn)},"name_ja":null,
            "description_vn":${s(descVn)},"description_en":${s(descEn)},"description_ja":${s(descJa)}}"""
    }

    private fun ok(body: String) = jsonResponse(HttpStatusCode.OK, body)

    @Test
    fun `rows map to AwardRecords in the order the server returned them`() = runBlocking {
        val result = load(ok("[${row(key = "a", sortOrder = 1)},${row(key = "b", nameVn = "Hai", sortOrder = 2)}]"))

        val awards = (result as LoadResult.Success).value
        assertEquals(listOf("a", "b"), awards.map { it.imageKey })
        assertEquals(LocalizedText("Top Talent", null, null), awards[0].name)
        assertEquals(LocalizedText("Mô tả", "Description", "  "), awards[0].description)
        assertEquals("Hai", awards[1].name.vn)
    }

    @Test
    fun `request reads every column ordered by sort_order with the user's token`() = runBlocking {
        load(ok("[${row()}]"))

        val request = stack!!.requests.single()
        assertEquals("/rest/v1/awards", request.url.encodedPath)
        assertEquals("*", request.url.parameters["select"])
        assertEquals("sort_order.asc.nullslast", request.url.parameters["order"]) // SDK default; column is NOT NULL
        assertEquals("Bearer ${PostgrestStack.ACCESS_TOKEN}", request.headers[HttpHeaders.Authorization])
        assertEquals("GET", request.method.value)
    }

    @Test
    fun `empty list is Success, not an error`() = runBlocking {
        assertEquals(LoadResult.Success(emptyList<AwardRecord>()), load(ok("[]")))
    }

    @Test
    fun `an unknown or blank image key is passed through for the UI to fall back`() = runBlocking {
        val awards = (load(ok("[${row(key = "something_new")},${row(key = "", sortOrder = 2)}]")) as LoadResult.Success).value

        assertEquals(listOf("something_new", ""), awards.map { it.imageKey })
    }

    @Test
    fun `one blank VN name or description fails the whole load`() = runBlocking {
        assertSame(LoadResult.Failure, load(ok("[${row()},${row(nameVn = " ", sortOrder = 2)}]")))
        assertSame(LoadResult.Failure, load(ok("[${row(descVn = "")}]")))
        assertSame(LoadResult.Failure, load(ok("[${row(nameVn = null)}]")))
    }

    @Test
    fun `a null image key or missing column is a Failure`() = runBlocking {
        assertSame(LoadResult.Failure, load(ok("[${row(key = null)}]")))
        assertSame(LoadResult.Failure, load(ok("""[{"id":"x","sort_order":1,"image_key":"k","name_vn":"n"}]""")))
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
    fun `500 and 403 are Failure, not Unauthorized`() = runBlocking {
        assertSame(LoadResult.Failure, load(jsonResponse(HttpStatusCode.InternalServerError, PostgrestBody.SERVER_ERROR)))
        assertSame(LoadResult.Failure, load(jsonResponse(HttpStatusCode.Forbidden, PostgrestBody.SERVER_ERROR)))
    }

    @Test
    fun `network error is a Failure`() = runBlocking {
        assertSame(LoadResult.Failure, load(failWith(IOException("offline"))))
    }
}
