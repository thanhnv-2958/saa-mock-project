package com.thanhdnv.saa.kudos.image

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * F005 INT-003: the session token goes only to the private `kudos-images` bucket of the configured Supabase host, read
 * per request; any other URL goes out untouched. Requests run through a real OkHttp chain that ends in a stub, so
 * nothing reaches the network.
 */
internal class KudosStorageAuthInterceptorTest {
    private var token: String? = "access-1"

    private fun interceptor(supabaseUrl: String = SUPABASE_URL) = KudosStorageAuthInterceptor(supabaseUrl) { token }

    /** Sends [url] through [interceptor] and returns the request as it would reach the network. */
    private fun sent(url: String, interceptor: Interceptor = interceptor()): Request {
        var seen: Request? = null
        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor { chain ->
                seen = chain.request()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("".toResponseBody())
                    .build()
            }
            .build()
        client.newCall(Request.Builder().url(url).build()).execute().close()
        return checkNotNull(seen)
    }

    @Test
    fun `a kudos image of the Supabase host gets the session token as a Bearer header`() {
        val request = sent(kudosImageUrl(SUPABASE_URL, "k-1/1.jpg"))

        assertEquals("Bearer access-1", request.header("Authorization"))
        // Step-1 finding: the local gateway serves Storage on the Bearer alone, so no apikey is added.
        assertNull(request.header("apikey"))
    }

    @Test
    fun `the token is read per request, so a refreshed token is used at once`() {
        val url = kudosImageUrl(SUPABASE_URL, "k-1/1.jpg")
        val interceptor = interceptor()

        val first = sent(url, interceptor)
        token = "access-2"
        val second = sent(url, interceptor)

        assertEquals("Bearer access-1", first.header("Authorization"))
        assertEquals("Bearer access-2", second.header("Authorization"))
    }

    @Test
    fun `without a session the request goes out with no Authorization header`() {
        token = null
        assertNull(sent(kudosImageUrl(SUPABASE_URL, "k-1/1.jpg")).header("Authorization"))

        token = "  "
        assertNull(sent(kudosImageUrl(SUPABASE_URL, "k-1/1.jpg")).header("Authorization"))
    }

    @Test
    fun `a token provider that fails sends the request without a token instead of crashing the call`() {
        val failing = KudosStorageAuthInterceptor(SUPABASE_URL) { throw IllegalStateException("no auth plugin") }

        assertNull(sent(kudosImageUrl(SUPABASE_URL, "k-1/1.jpg"), failing).header("Authorization"))
    }

    @Test
    fun `the same path on another host, look-alike host, port or scheme never gets the token`() {
        listOf(
            "https://evil.example/storage/v1/object/authenticated/kudos-images/k-1/1.jpg",
            "http://10.0.2.2.evil.example:54321/storage/v1/object/authenticated/kudos-images/k-1/1.jpg",
            "http://10.0.2.2:54322/storage/v1/object/authenticated/kudos-images/k-1/1.jpg",
            "https://10.0.2.2:54321/storage/v1/object/authenticated/kudos-images/k-1/1.jpg",
            "http://10.0.2.2:54321@evil.example/storage/v1/object/authenticated/kudos-images/k-1/1.jpg",
        ).forEach { url -> assertNull(url, sent(url).header("Authorization")) }
    }

    @Test
    fun `other paths on the Supabase host never get the token`() {
        listOf(
            "$SUPABASE_URL/rest/v1/kudos_feed",
            "$SUPABASE_URL/storage/v1/object/public/kudos-images/k-1/1.jpg",
            "$SUPABASE_URL/storage/v1/object/authenticated/other-bucket/k-1/1.jpg",
            "$SUPABASE_URL/storage/v1/object/authenticated/kudos-images-copy/k-1/1.jpg",
            "$SUPABASE_URL/storage/v1/object/authenticated/kudos-images/../other-bucket/k-1/1.jpg",
            "$SUPABASE_URL/storage/v1/object/authenticated/kudos-images/",
        ).forEach { url -> assertNull(url, sent(url).header("Authorization")) }
    }

    @Test
    fun `an unusable Supabase URL never adds the token anywhere`() {
        val misconfigured = interceptor(supabaseUrl = " ")

        assertNull(sent(kudosImageUrl(SUPABASE_URL, "k-1/1.jpg"), misconfigured).header("Authorization"))
    }

    private companion object {
        const val SUPABASE_URL = "http://10.0.2.2:54321"
    }
}
