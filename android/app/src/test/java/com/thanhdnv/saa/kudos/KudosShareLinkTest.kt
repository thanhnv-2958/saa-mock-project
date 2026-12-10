package com.thanhdnv.saa.kudos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** F005 BR-010 / SC-007 (path part): "<prefix>/kudos/<id>" with one slash at the join. */
internal class KudosShareLinkTest {
    @Test
    fun `a prefix without a trailing slash is joined with one slash`() {
        assertEquals("https://sun.example/kudos/k-1", KudosShareLink.of("https://sun.example", "k-1"))
    }

    @Test
    fun `a prefix with a trailing slash gives the same link, never a double slash`() {
        assertEquals("https://sun.example/kudos/k-1", KudosShareLink.of("https://sun.example/", "k-1"))
        assertEquals("https://sun.example/kudos/k-1", KudosShareLink.of("https://sun.example///", "k-1"))
    }

    @Test
    fun `a prefix with a path keeps it`() {
        assertEquals("https://sun.example/app/kudos/k-1", KudosShareLink.of("https://sun.example/app/", "k-1"))
    }

    @Test
    fun `a blank prefix is rejected instead of copying a broken link`() {
        assertThrows(IllegalArgumentException::class.java) { KudosShareLink.of("", "k-1") }
        assertThrows(IllegalArgumentException::class.java) { KudosShareLink.of("  /", "k-1") }
    }

    @Test
    fun `a blank kudos id is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { KudosShareLink.of("https://sun.example", " ") }
    }
}
