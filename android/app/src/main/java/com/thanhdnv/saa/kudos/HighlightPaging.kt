package com.thanhdnv.saa.kudos

/** Paging rules of the Highlight carousel (0..5 cards, 0-based pages). A page can outlive its data after a refresh. */
object HighlightPaging {
    /** [page] pulled into `0..count-1`; 0 when there is no card. */
    fun clamp(page: Int, count: Int): Int = if (count <= 0) 0 else page.coerceIn(0, count - 1)

    fun canPrev(page: Int): Boolean = page > 0

    fun canNext(page: Int, count: Int): Boolean = page < count - 1
}
