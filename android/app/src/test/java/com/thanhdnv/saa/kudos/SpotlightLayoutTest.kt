package com.thanhdnv.saa.kudos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ceil
import kotlin.math.sqrt

/** F005 ALG-002 / BR-009 / SC-004: same receivers + seed give the same board; every name keeps its own cell. */
internal class SpotlightLayoutTest {
    private fun receivers(count: Int) = (1..count).map { SpotlightReceiver("id-%03d".format(it), "Name $it") }

    @Test
    fun `no receiver gives an empty board`() {
        assertEquals(emptyList<SpotlightPlacement>(), SpotlightLayout.layout(emptyList(), seed = 1))
    }

    @Test
    fun `one receiver sits inside the board`() {
        val placement = SpotlightLayout.layout(receivers(1), seed = 1).single()

        assertEquals("id-001", placement.id)
        assertInside(placement)
    }

    @Test
    fun `the same input gives the same layout on every call`() {
        val input = receivers(40)

        assertEquals(SpotlightLayout.layout(input, seed = 7), SpotlightLayout.layout(input, seed = 7))
    }

    @Test
    fun `the order the receivers arrive in does not change the layout`() {
        val input = receivers(25)

        assertEquals(SpotlightLayout.layout(input, seed = 3), SpotlightLayout.layout(input.reversed(), seed = 3))
    }

    @Test
    fun `another seed gives another layout`() {
        val input = receivers(25)

        assertNotEquals(SpotlightLayout.layout(input, seed = 1), SpotlightLayout.layout(input, seed = 2))
    }

    @Test
    fun `every fraction is strictly between 0 and 1 for up to 100 names`() {
        for (count in listOf(2, 7, 16, 33, 99, 100)) {
            SpotlightLayout.layout(receivers(count), seed = 11).forEach(::assertInside)
        }
    }

    @Test
    fun `100 names land in 100 distinct grid cells`() {
        val count = 100
        val cols = ceil(sqrt(count.toDouble())).toInt()
        val rows = ceil(count / cols.toDouble()).toInt()

        val placements = SpotlightLayout.layout(receivers(count), seed = 42)
        val cells = placements.map { (it.xFraction * cols).toInt() to (it.yFraction * rows).toInt() }

        assertEquals(count, cells.toSet().size)
    }

    @Test
    fun `a name never leaves its own cell, so two names never overlap`() {
        val count = 37
        val cols = ceil(sqrt(count.toDouble())).toInt()
        val rows = ceil(count / cols.toDouble()).toInt()

        SpotlightLayout.layout(receivers(count), seed = 5).forEachIndexed { index, p ->
            assertEquals(index % cols, (p.xFraction * cols).toInt())
            assertEquals(index / cols, (p.yFraction * rows).toInt())
        }
    }

    @Test
    fun `placements come back one per receiver in id order`() {
        val result = SpotlightLayout.layout(receivers(10).reversed(), seed = 1)

        assertEquals(receivers(10).map { it.id }, result.map { it.id })
    }

    @Test
    fun `the layout is pinned, so a change to the hash is noticed`() {
        // Same names must stay in the same place across releases (BR-009): update only on purpose.
        val placements = SpotlightLayout.layout(receivers(4), seed = 2025)

        assertEquals(0.41604f, placements[0].xFraction, 0.0001f)
        assertEquals(0.05161f, placements[0].yFraction, 0.0001f)
        assertEquals(0.64199f, placements[3].xFraction, 0.0001f)
        assertEquals(0.62454f, placements[3].yFraction, 0.0001f)
    }

    private fun assertInside(p: SpotlightPlacement) {
        assertTrue("x=${p.xFraction}", p.xFraction > 0f && p.xFraction < 1f)
        assertTrue("y=${p.yFraction}", p.yFraction > 0f && p.yFraction < 1f)
    }
}
