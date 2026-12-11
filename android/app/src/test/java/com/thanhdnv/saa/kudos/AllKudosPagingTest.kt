package com.thanhdnv.saa.kudos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** F005 ALG-004: the keyset cursor is the last card, the end is a short page, and the next page starts 3 cards early. */
internal class AllKudosPagingTest {
    private fun rows(count: Int) = allKudosRows(0, count)

    @Test
    fun `the cursor is the created_at and id of the last card, null when there is none`() {
        val items = rows(3)

        assertEquals(KudosPageCursor(items[2].createdAt, "all-2"), AllKudosPaging.cursor(items))
        assertNull(AllKudosPaging.cursor(emptyList()))
    }

    @Test
    fun `a full page leaves the tail idle, a shorter one or none ends the list`() {
        assertEquals(AllKudosTail.Idle, AllKudosPaging.tailAfter(rows(ALL_KUDOS_PAGE_SIZE)))
        assertEquals(AllKudosTail.End, AllKudosPaging.tailAfter(rows(ALL_KUDOS_PAGE_SIZE - 1)))
        assertEquals(AllKudosTail.End, AllKudosPaging.tailAfter(emptyList()))
    }

    @Test
    fun `near the end is the last 3 cards and the last one, never on an empty list`() {
        assertFalse(AllKudosPaging.isNearEnd(lastVisibleIndex = 5, itemCount = 10))
        assertTrue(AllKudosPaging.isNearEnd(lastVisibleIndex = 6, itemCount = 10))
        assertTrue(AllKudosPaging.isNearEnd(lastVisibleIndex = 9, itemCount = 10))
        assertTrue(AllKudosPaging.isNearEnd(lastVisibleIndex = 0, itemCount = 1))
        assertTrue(AllKudosPaging.isNearEnd(lastVisibleIndex = 0, itemCount = 4))
        assertFalse(AllKudosPaging.isNearEnd(lastVisibleIndex = 0, itemCount = 5))
        assertFalse(AllKudosPaging.isNearEnd(lastVisibleIndex = 0, itemCount = 0))
        assertFalse(AllKudosPaging.isNearEnd(lastVisibleIndex = -1, itemCount = 10))
    }
}
