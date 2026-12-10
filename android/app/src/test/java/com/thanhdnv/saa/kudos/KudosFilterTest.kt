package com.thanhdnv.saa.kudos

import org.junit.Assert.assertEquals
import org.junit.Test

/** F005 BR-003: dropdown rows toggle, card hashtags only set, and the two filters never touch each other. */
internal class KudosFilterTest {
    @Test
    fun `selecting a hashtag sets it and leaves the department`() {
        val filter = KudosFilter(department = "CECV10").selectHashtag("h1")

        assertEquals(KudosFilter(hashtagId = "h1", department = "CECV10"), filter)
    }

    @Test
    fun `selecting the selected hashtag again clears it and keeps the department`() {
        val filter = KudosFilter(hashtagId = "h1", department = "CECV10").selectHashtag("h1")

        assertEquals(KudosFilter(hashtagId = null, department = "CECV10"), filter)
    }

    @Test
    fun `selecting another hashtag replaces the selected one`() {
        assertEquals("h2", KudosFilter(hashtagId = "h1").selectHashtag("h2").hashtagId)
    }

    @Test
    fun `selecting a department sets it and the same one again clears it`() {
        val selected = KudosFilter(hashtagId = "h1").selectDepartment("CECV10")

        assertEquals(KudosFilter(hashtagId = "h1", department = "CECV10"), selected)
        assertEquals(KudosFilter(hashtagId = "h1", department = null), selected.selectDepartment("CECV10"))
    }

    @Test
    fun `selecting another department replaces the selected one`() {
        assertEquals("OPS", KudosFilter(department = "CECV10").selectDepartment("OPS").department)
    }

    @Test
    fun `tapping a card hashtag sets it`() {
        assertEquals(KudosFilter(hashtagId = "h1"), KudosFilter().tapCardHashtag("h1"))
        assertEquals("h2", KudosFilter(hashtagId = "h1").tapCardHashtag("h2").hashtagId)
    }

    @Test
    fun `tapping the selected card hashtag keeps it, unlike the dropdown row`() {
        val filter = KudosFilter(hashtagId = "h1", department = "CECV10")

        assertEquals(filter, filter.tapCardHashtag("h1"))
    }
}
