package com.thanhdnv.saa.kudos

import org.junit.Assert.assertEquals
import org.junit.Test

/** F005 ALG-001 / SC-003: thresholds are inclusive at 10, 20 and 50. */
internal class KudosStarsTest {
    @Test
    fun `below ten kudos there is no star`() {
        assertEquals(0, KudosStars.of(0))
        assertEquals(0, KudosStars.of(9))
    }

    @Test
    fun `ten to nineteen kudos give one star`() {
        assertEquals(1, KudosStars.of(10))
        assertEquals(1, KudosStars.of(19))
    }

    @Test
    fun `twenty to forty nine kudos give two stars`() {
        assertEquals(2, KudosStars.of(20))
        assertEquals(2, KudosStars.of(49))
    }

    @Test
    fun `fifty kudos or more give three stars and no more`() {
        assertEquals(3, KudosStars.of(50))
        assertEquals(3, KudosStars.of(10_000))
    }

    @Test
    fun `a negative count gives no star`() {
        assertEquals(0, KudosStars.of(-1))
        assertEquals(0, KudosStars.of(Int.MIN_VALUE))
    }
}
