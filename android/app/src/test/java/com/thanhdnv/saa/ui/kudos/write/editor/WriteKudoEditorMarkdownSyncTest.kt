package com.thanhdnv.saa.ui.kudos.write.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** F007 § 5.2 editor <-> form Markdown: echoes of the editor's own writes never re-seed it (W1); a failed read is never silent (W6). */
class WriteKudoEditorMarkdownSyncTest {
    private val written = mutableListOf<String>()
    private var unreadable = 0

    private fun sync(seed: String = "", failLoudly: Boolean = false) = WriteKudoEditorMarkdownSync(failLoudly).apply { seeded(seed) }

    private fun WriteKudoEditorMarkdownSync.edit(markdown: String) = onEdited({ markdown }, { written += it }, { unreadable++ })

    private fun WriteKudoEditorMarkdownSync.editFails() = onEdited({ throw IllegalStateException("mapping") }, { written += it }, { unreadable++ })

    @Test
    fun `a change is written once and its echo does not re-seed`() {
        val sync = sync()
        sync.edit("a")
        sync.edit("a")
        assertEquals(listOf("a"), written)
        assertFalse(sync.shouldSeed("a"))
    }

    @Test
    fun `a late echo of an earlier change does not re-seed over newer typing`() {
        val sync = sync()
        sync.edit("a")
        sync.edit("ab") // typed before the form's "a" came back
        assertFalse("the stale echo of \"a\" would drop the \"b\"", sync.shouldSeed("a"))
        assertFalse(sync.shouldSeed("ab"))
        assertEquals(listOf("a", "ab"), written)
    }

    @Test
    fun `the newest echo settles the older ones it overtook`() {
        val sync = sync()
        sync.edit("a")
        sync.edit("ab")
        assertFalse(sync.shouldSeed("ab")) // the form skipped "a"
        assertTrue("\"a\" is no longer pending: now it is a new form value", sync.shouldSeed("a"))
    }

    @Test
    fun `a value the editor never wrote re-seeds it and clears what was pending`() {
        val sync = sync()
        sync.edit("a")
        assertTrue("a reset", sync.shouldSeed(""))
        sync.seeded("")
        assertFalse(sync.shouldSeed(""))
        assertTrue("\"a\" was written before the reset: not an echo any more", sync.shouldSeed("a"))
    }

    @Test
    fun `an unreadable edit is reported, nothing is written, and the next readable one is written even if unchanged`() {
        val sync = sync(seed = "a")
        sync.editFails()
        assertEquals(1, unreadable)
        assertEquals(emptyList<String>(), written)

        sync.edit("a")
        assertEquals("the form learns its content is readable again", listOf("a"), written)
        sync.edit("a")
        assertEquals(listOf("a"), written)
    }

    @Test
    fun `a debug build throws an unreadable edit`() {
        val sync = sync(failLoudly = true)
        assertThrows(IllegalStateException::class.java) { sync.editFails() }
        assertEquals(0, unreadable)
    }
}
