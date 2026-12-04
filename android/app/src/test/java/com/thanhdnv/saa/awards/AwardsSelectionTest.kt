package com.thanhdnv.saa.awards

import com.thanhdnv.saa.awards.AwardsScrollTarget.ImageBlock
import com.thanhdnv.saa.awards.AwardsScrollTarget.Top
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** F004 BR-008: the selected award is an id, the first award by default, and falls back to the first when gone. */
internal class AwardsSelectionTest {
    private val ids = listOf("award-a", "award-b", "award-c")

    @Test
    fun `the default selection shows the first award and asks for no scroll`() {
        val selection = AwardsSelection()

        assertEquals("award-a", selection.effectiveId(ids))
        assertNull(selection.pendingScroll)
    }

    @Test
    fun `ABOUT AWARD opens at the first award from the top, replacing another selection`() {
        val selection = AwardsSelection().select("award-c").openAt(null)

        assertEquals(AwardsSelection(null, Top), selection)
        assertEquals("award-a", selection.effectiveId(ids))
    }

    @Test
    fun `Chi tiet opens at its award from the top, replacing another selection`() {
        val selection = AwardsSelection().select("award-c").openAt("award-b")

        assertEquals(AwardsSelection("award-b", Top), selection)
        assertEquals("award-b", selection.effectiveId(ids))
    }

    @Test
    fun `a menu choice selects the award and scrolls to its image block`() {
        val selection = AwardsSelection().select("award-b")

        assertEquals(AwardsSelection("award-b", ImageBlock), selection)
        assertEquals("award-b", selection.effectiveId(ids))
    }

    @Test
    fun `choosing the award already selected still scrolls to the image block`() {
        assertEquals(AwardsSelection("award-b", ImageBlock), AwardsSelection("award-b").select("award-b"))
    }

    @Test
    fun `new data that still holds the selected id changes nothing`() {
        val selection = AwardsSelection("award-b", ImageBlock)

        assertEquals(selection, selection.reconciled(ids))
    }

    @Test
    fun `new data never touches the default selection, even when it is empty`() {
        assertEquals(AwardsSelection(), AwardsSelection().reconciled(ids))
        assertEquals(AwardsSelection(), AwardsSelection().reconciled(emptyList()))
    }

    @Test
    fun `a selected id that is gone falls back to the first award from the top`() {
        val selection = AwardsSelection("award-gone").reconciled(ids)

        assertEquals(AwardsSelection(null, Top), selection)
        assertEquals("award-a", selection.effectiveId(ids))
    }

    @Test
    fun `a Chi tiet target missing from the data shows the first award and falls back once reconciled`() {
        val opened = AwardsSelection().openAt("award-deleted")

        assertEquals("award-a", opened.effectiveId(ids))
        assertEquals(AwardsSelection(null, Top), opened.reconciled(ids))
    }

    @Test
    fun `there is no award to show in an empty list`() {
        assertNull(AwardsSelection().effectiveId(emptyList()))
        assertNull(AwardsSelection("award-b").effectiveId(emptyList()))
    }

    @Test
    fun `a handled scroll clears the request and keeps the award`() {
        assertEquals(AwardsSelection("award-b"), AwardsSelection("award-b", Top).scrollHandled())
        assertEquals(AwardsSelection("award-b"), AwardsSelection("award-b", ImageBlock).scrollHandled())
    }
}
