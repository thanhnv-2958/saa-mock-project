package com.thanhdnv.saa.kudos

import org.junit.Assert.assertEquals
import org.junit.Test

/** F005 ALG-003 / SC-004: scale clamped to 1..4, offset to w*(s-1)/2 by h*(s-1)/2, reset state = default. */
internal class SpotlightTransformTest {
    private val w = 400
    private val h = 200

    @Test
    fun `the default is the reset state`() {
        assertEquals(SpotlightTransform(1f, 0f, 0f), SpotlightTransform())
    }

    @Test
    fun `at 1x any pan is clamped to zero`() {
        assertEquals(SpotlightTransform(), SpotlightTransform().applied(1f, 120f, -80f, w, h))
    }

    @Test
    fun `zooming in multiplies the scale`() {
        assertEquals(2f, SpotlightTransform().applied(2f, 0f, 0f, w, h).scale, 0f)
        assertEquals(3f, SpotlightTransform(scale = 2f).applied(1.5f, 0f, 0f, w, h).scale, 0f)
    }

    @Test
    fun `scale stops at 4x`() {
        assertEquals(4f, SpotlightTransform().applied(4f, 0f, 0f, w, h).scale, 0f)
        assertEquals(4f, SpotlightTransform(scale = 3f).applied(10f, 0f, 0f, w, h).scale, 0f)
    }

    @Test
    fun `scale never goes below 1x`() {
        assertEquals(1f, SpotlightTransform().applied(0.5f, 0f, 0f, w, h).scale, 0f)
        assertEquals(1f, SpotlightTransform(scale = 2f).applied(0.1f, 0f, 0f, w, h).scale, 0f)
    }

    @Test
    fun `pan inside the bounds is applied as is`() {
        val result = SpotlightTransform(scale = 2f).applied(1f, 100f, -50f, w, h)

        assertEquals(SpotlightTransform(2f, 100f, -50f), result)
    }

    @Test
    fun `pan accumulates over frames`() {
        val result = SpotlightTransform(scale = 2f, offsetX = 60f, offsetY = -10f).applied(1f, 30f, -20f, w, h)

        assertEquals(SpotlightTransform(2f, 90f, -30f), result)
    }

    @Test
    fun `pan stops at half the extra size on each side`() {
        // 3x: max offset = 400 * 2 / 2 = 400 and 200 * 2 / 2 = 200
        val high = SpotlightTransform(scale = 3f).applied(1f, 9_999f, 9_999f, w, h)
        val low = SpotlightTransform(scale = 3f).applied(1f, -9_999f, -9_999f, w, h)

        assertEquals(SpotlightTransform(3f, 400f, 200f), high)
        assertEquals(SpotlightTransform(3f, -400f, -200f), low)
    }

    @Test
    fun `the bound at 4x is 1·5 widths and heights`() {
        val result = SpotlightTransform().applied(8f, 9_999f, -9_999f, w, h)

        assertEquals(SpotlightTransform(4f, 600f, -300f), result)
    }

    @Test
    fun `zooming out pulls the offset back inside the smaller bounds`() {
        val result = SpotlightTransform(scale = 4f, offsetX = 600f, offsetY = -300f).applied(0.5f, 0f, 0f, w, h)

        assertEquals(SpotlightTransform(2f, 200f, -100f), result)
    }

    @Test
    fun `back at 1x the offset is zero again`() {
        val result = SpotlightTransform(scale = 2f, offsetX = 200f, offsetY = 100f).applied(0.1f, 0f, 0f, w, h)

        assertEquals(SpotlightTransform(), result)
    }

    @Test
    fun `a bad gesture frame is ignored instead of poisoning the state`() {
        val start = SpotlightTransform(scale = 2f, offsetX = 50f, offsetY = 20f)

        assertEquals(start, start.applied(Float.NaN, Float.NaN, Float.POSITIVE_INFINITY, w, h))
        assertEquals(start, start.applied(0f, 0f, 0f, w, h))
        assertEquals(start, start.applied(-2f, 0f, 0f, w, h))
    }

    @Test
    fun `an unmeasured board allows no offset`() {
        assertEquals(SpotlightTransform(2f, 0f, 0f), SpotlightTransform().applied(2f, 50f, 50f, 0, 0))
        assertEquals(SpotlightTransform(2f, 0f, 0f), SpotlightTransform().applied(2f, 50f, 50f, -5, -5))
    }
}
