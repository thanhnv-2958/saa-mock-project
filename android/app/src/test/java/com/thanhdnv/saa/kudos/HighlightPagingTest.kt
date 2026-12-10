package com.thanhdnv.saa.kudos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Highlight carousel holds 0..5 cards; a remembered page can be out of range after a refresh. */
internal class HighlightPagingTest {
    @Test
    fun `a page inside the range stays`() {
        assertEquals(0, HighlightPaging.clamp(0, 5))
        assertEquals(3, HighlightPaging.clamp(3, 5))
        assertEquals(4, HighlightPaging.clamp(4, 5))
    }

    @Test
    fun `a page past the last card falls back to the last card`() {
        assertEquals(4, HighlightPaging.clamp(5, 5))
        assertEquals(1, HighlightPaging.clamp(4, 2))
    }

    @Test
    fun `a negative page falls back to the first card`() {
        assertEquals(0, HighlightPaging.clamp(-1, 5))
    }

    @Test
    fun `with no card the page is 0`() {
        assertEquals(0, HighlightPaging.clamp(0, 0))
        assertEquals(0, HighlightPaging.clamp(3, 0))
        assertEquals(0, HighlightPaging.clamp(3, -1))
    }

    @Test
    fun `previous is possible everywhere but on the first page`() {
        assertFalse(HighlightPaging.canPrev(0))
        assertTrue(HighlightPaging.canPrev(1))
        assertTrue(HighlightPaging.canPrev(4))
    }

    @Test
    fun `next is possible everywhere but on the last page`() {
        assertTrue(HighlightPaging.canNext(0, 5))
        assertTrue(HighlightPaging.canNext(3, 5))
        assertFalse(HighlightPaging.canNext(4, 5))
    }

    @Test
    fun `a single card or none allows no paging`() {
        assertFalse(HighlightPaging.canPrev(0))
        assertFalse(HighlightPaging.canNext(0, 1))
        assertFalse(HighlightPaging.canNext(0, 0))
    }
}
