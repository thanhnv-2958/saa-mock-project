package com.thanhdnv.saa.kudos.image

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** F005 INT-003: `<SUPABASE_URL>/storage/v1/object/authenticated/kudos-images/<storage_path>`, no token in the URL. */
internal class KudosImageUrlsTest {
    @Test
    fun `a base without a trailing slash is joined to the bucket route with one slash`() {
        assertEquals(
            "http://10.0.2.2:54321/storage/v1/object/authenticated/kudos-images/k-1/1.jpg",
            kudosImageUrl("http://10.0.2.2:54321", "k-1/1.jpg"),
        )
    }

    @Test
    fun `slashes around the base and the path give the same URL, never a double slash`() {
        val expected = "https://abc.supabase.co/storage/v1/object/authenticated/kudos-images/k-1/2.png"
        assertEquals(expected, kudosImageUrl("https://abc.supabase.co/", "k-1/2.png"))
        assertEquals(expected, kudosImageUrl("https://abc.supabase.co///", "/k-1/2.png"))
    }

    @Test
    fun `the slashes of the storage path stay segment separators`() {
        val url = kudosImageUrl("https://abc.supabase.co", "9f1c/nested/5.webp").toHttpUrl()

        assertEquals(
            listOf("storage", "v1", "object", "authenticated", "kudos-images", "9f1c", "nested", "5.webp"),
            url.pathSegments,
        )
    }

    @Test
    fun `characters that would change the URL are percent-encoded inside their segment`() {
        val url = kudosImageUrl("https://abc.supabase.co", "k 1/a+b?c#d%.jpg")

        assertEquals(
            "https://abc.supabase.co/storage/v1/object/authenticated/kudos-images/k%201/a%2Bb%3Fc%23d%25.jpg",
            url,
        )
        assertEquals(listOf("k 1", "a+b?c#d%.jpg"), url.toHttpUrl().pathSegments.takeLast(2))
    }

    @Test
    fun `the URL carries no query, so no token and no signed-URL parameter`() {
        val url = kudosImageUrl("https://abc.supabase.co", "k-1/1.jpg").toHttpUrl()

        assertNull(url.query)
        assertNull(url.fragment)
    }

    @Test
    fun `the bucket root is the prefix every image URL starts with`() {
        val root = kudosImagesRoot("https://abc.supabase.co/")

        assertEquals("https://abc.supabase.co/storage/v1/object/authenticated/kudos-images/", root)
        assertEquals(true, kudosImageUrl("https://abc.supabase.co", "k-1/1.jpg").startsWith(root))
    }
}
