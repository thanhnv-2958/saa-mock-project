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
        id: String = "3f1b6a52-0000-4000-8000-00000000000$sortOrder",
        quantity: String? = "10",
        unitVn: String? = "Cá nhân",
        unitEn: String? = "Individual",
        prizes: String = "[${prize()}]",
    ): String {
        fun s(v: String?) = v?.let { "\"$it\"" } ?: "null"
        val quantityField = quantity?.let { "\"quantity\":$it," } ?: ""
        return """{"id":"$id","sort_order":$sortOrder,"image_key":${s(key)},
            "name_vn":${s(nameVn)},"name_en":${s(nameEn)},"name_ja":null,
            "description_vn":${s(descVn)},"description_en":${s(descEn)},"description_ja":${s(descJa)},
            $quantityField"quantity_unit_vn":${s(unitVn)},"quantity_unit_en":${s(unitEn)},"quantity_unit_ja":null,
            "award_prizes":$prizes}"""
    }

    private fun prize(
        amount: Long = 15_000_000,
        noteVn: String? = "cho giải cá nhân",
        noteEn: String? = "per individual award",
        sortOrder: Int = 1,
    ): String {
        fun s(v: String?) = v?.let { "\"$it\"" } ?: "null"
        return """{"id":"p$sortOrder","award_id":"a","sort_order":$sortOrder,"amount_vnd":$amount,
            "note_vn":${s(noteVn)},"note_en":${s(noteEn)},"note_ja":null}"""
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
    fun `request is a GET ordered by sort_order with the user's token`() = runBlocking {
        load(ok("[${row()}]"))

        val request = stack!!.requests.single()
        assertEquals("/rest/v1/awards", request.url.encodedPath)
        assertEquals("sort_order.asc.nullslast", request.url.parameters["order"]) // SDK default; column is NOT NULL
        assertEquals("Bearer ${PostgrestStack.ACCESS_TOKEN}", request.headers[HttpHeaders.Authorization])
        assertEquals("GET", request.method.value)
    }

    @Test
    fun `nested JSON maps id, quantity, unit and prizes in the order the server returned them`() = runBlocking {
        val twoPrizes = "[${prize(5_000_000, "một", sortOrder = 1)},${prize(15_000_000, "hai", noteEn = null, sortOrder = 2)}]"

        val awards = (load(ok("[${row(id = "id-1", quantity = "2", prizes = twoPrizes)}]")) as LoadResult.Success).value

        val award = awards.single()
        assertEquals("id-1", award.id)
        assertEquals(2, award.quantity)
        assertEquals(LocalizedText("Cá nhân", "Individual", null), award.quantityUnit)
        assertEquals(
            listOf(
                AwardPrize(5_000_000L, LocalizedText("một", "per individual award", null)),
                AwardPrize(15_000_000L, LocalizedText("hai", null, null)),
            ),
            award.prizes,
        )
    }

    @Test
    fun `an award without prizes has an empty list, not a failure`() = runBlocking {
        val awards = (load(ok("[${row(prizes = "[]")}]")) as LoadResult.Success).value

        assertEquals(emptyList<AwardPrize>(), awards.single().prizes)
    }

    @Test
    fun `request embeds award_prizes and orders both levels by sort_order`() = runBlocking {
        load(ok("[${row()}]"))

        val url = stack!!.requests.single().url
        assertEquals("*,award_prizes(*)", url.parameters["select"]?.replace(" ", ""))
        assertEquals("sort_order.asc.nullslast", url.parameters["order"])
        assertEquals("sort_order.asc.nullslast", url.parameters["award_prizes.order"])
    }

    @Test
    fun `a blank VN unit or prize note, a missing quantity or a missing prize amount fails the whole load`() = runBlocking {
        assertSame(LoadResult.Failure, load(ok("[${row(unitVn = " ")}]")))
        assertSame(LoadResult.Failure, load(ok("[${row(unitVn = null)}]")))
        assertSame(LoadResult.Failure, load(ok("[${row(prizes = "[${prize(noteVn = "")}]")}]")))
        assertSame(LoadResult.Failure, load(ok("[${row(quantity = null)}]")))
        assertSame(LoadResult.Failure, load(ok("[${row(quantity = "null")}]")))
        assertSame(LoadResult.Failure, load(ok("[${row(prizes = """[{"sort_order":1,"note_vn":"n"}]""")}]")))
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
