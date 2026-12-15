package com.thanhdnv.saa.kudos.write

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KudosImageScalingTest {
    @Test
    fun `a landscape photo shrinks so the long edge is 1920 and the ratio holds`() =
        assertEquals(1920 to 1440, scaledSize(4000, 3000))

    @Test
    fun `a portrait photo shrinks on its height`() = assertEquals(1440 to 1920, scaledSize(3000, 4000))

    @Test
    fun `a square photo shrinks to 1920 by 1920`() = assertEquals(1920 to 1920, scaledSize(3000, 3000))

    @Test
    fun `an image within the limit is unchanged`() {
        assertEquals(1080 to 1920, scaledSize(1080, 1920))
        assertEquals(1920 to 1080, scaledSize(1920, 1080))
        assertEquals(1919 to 1, scaledSize(1919, 1))
    }

    @Test
    fun `a very thin image never collapses to 0 px`() {
        val (w, h) = scaledSize(100_000, 1)
        assertEquals(1920, w)
        assertTrue("height was $h", h >= 1)
    }

    @Test
    fun `the limit is a parameter`() = assertEquals(50 to 25, scaledSize(200, 100, maxEdge = 50))
}
