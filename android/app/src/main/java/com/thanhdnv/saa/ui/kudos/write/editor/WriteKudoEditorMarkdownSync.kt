package com.thanhdnv.saa.ui.kudos.write.editor

import android.util.Log

/**
 * The editor's side of the form's Markdown (F007 § 5.2). Plain state, no editor library: [WriteKudoEditorController] feeds it.
 *
 * Echoes: each edit is written to the form, whose value comes back a frame or more later, possibly after newer edits were
 * written. Every value written and not seen back yet is the editor's own echo and never re-seeds it (re-seeding with an older
 * one would drop the newest keystrokes); only a value the editor never wrote (reset, rotation, Community Standards) does.
 *
 * A failed read: the mapping to Markdown is total, so a throw is a bug. It is logged (its class only, never the content);
 * [failLoudly] (debug builds) throws it on, otherwise the form is told, keeps its last value and refuses to send it, and the
 * next readable edit is written even if it equals that value.
 */
internal class WriteKudoEditorMarkdownSync(private val failLoudly: Boolean) {
    /** The Markdown the editor shows: the last one written to the form or seeded from it. */
    private var shown = ""

    /** Written to the form and not seen back yet, oldest first. */
    private val unechoed = ArrayDeque<String>()

    /** The last edit could not be read. */
    private var readFailed = false

    /** The editor now shows [markdown], taken from the form: nothing is pending. */
    fun seeded(markdown: String) {
        shown = markdown
        unechoed.clear()
        readFailed = false
    }

    /** The form holds [markdown]: true when the editor must be seeded with it, false for its own echo or what it shows. */
    fun shouldSeed(markdown: String): Boolean {
        val echo = unechoed.indexOf(markdown) // the oldest match: echoes come back in the order they were written
        if (echo < 0) return markdown != shown
        repeat(echo + 1) { unechoed.removeFirst() } // the older ones were overtaken: their echo is not coming any more
        return false
    }

    /** The editor changed: [read] its Markdown and [write] it when it is new; [unreadable] when it cannot be read. */
    fun onEdited(read: () -> String, write: (String) -> Unit, unreadable: () -> Unit) {
        val markdown = try {
            read()
        } catch (e: RuntimeException) {
            Log.e(TAG, "Content not mapped to Markdown: ${e::class.simpleName}") // never the content itself
            if (failLoudly) throw e
            readFailed = true
            unreadable()
            return
        }
        if (markdown == shown && !readFailed) return
        readFailed = false
        shown = markdown
        unechoed.addLast(markdown)
        write(markdown)
    }

    private companion object {
        const val TAG = "WriteKudoEditor"
    }
}
