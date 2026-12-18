package com.thanhdnv.saa.kudos.richtext

/** Largest raw Markdown string `kudos.content` accepts (migration `raise_kudos_content_raw_max_length`, BR-031). */
const val KUDOS_CONTENT_RAW_MAX_LENGTH = 4000

/** Blank fillers outside the format category: Hangul fillers U+115F, U+1160, U+3164, U+FFA0, Braille blank U+2800, CGJ U+034F. */
private val BLANK_FILLERS = intArrayOf(0x115F, 0x1160, 0x3164, 0xFFA0, 0x2800, 0x034F)

/** Rules that read the Markdown model; the only copy of the link allow-list (BR-033, FR-610). */
object KudosRichTextRules {
    /**
     * BR-031: characters a reader sees. Markers, list and quote prefixes and link addresses count 0, a link counts its
     * text, a mention its name without "@", each block break 1. Counted like the stored text is sent: trimmed, as UTF-16
     * units (the unit [validateWriteKudo] uses for every field).
     */
    fun visibleLength(markdown: String): Int {
        val blocks = KudosMarkdownParser.parse(markdown.trim()).blocks
        val breaks = (blocks.size - 1).coerceAtLeast(0)
        return breaks + blocks.sumOf { block -> block.spans.sumOf { visibleText(it).length } }
    }

    /**
     * BR-019: some visible character is neither whitespace, nor a format character (Unicode Cf: U+200B, the editor's empty-line
     * anchor, U+200C..U+200F, U+2060, U+FEFF, U+00AD, bidi marks), nor a blank filler (U+3164 ...): a Kudo of those reads empty.
     */
    fun hasVisibleText(markdown: String): Boolean =
        KudosMarkdownParser.parse(markdown).blocks.any { block -> block.spans.any { span -> visibleText(span).hasSeenCharacter() } }

    /** BR-033 / FR-610: http or https (any case) with a host part, no whitespace or control character, after trimming. */
    fun isAllowedLinkUrl(url: String): Boolean {
        val trimmed = url.trim()
        val rest = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed.substring("https://".length)
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed.substring("http://".length)
            else -> return false
        }
        return rest.isNotEmpty() && trimmed.none { it.isWhitespace() || it.isISOControl() }
    }

    /** FR-324: the "@" at [atIndex] opens suggestions only at the start of the text or after whitespace. */
    fun isMentionTriggerAt(text: String, atIndex: Int): Boolean =
        text.getOrNull(atIndex) == '@' && (atIndex == 0 || text[atIndex - 1].isWhitespace())

    /** By code point, so a format character outside the BMP (U+E0001 ...) is one character, not two surrogates. */
    private fun String.hasSeenCharacter(): Boolean {
        var i = 0
        while (i < length) {
            val c = codePointAt(i)
            val blank = Character.isWhitespace(c) || Character.isSpaceChar(c) || Character.getType(c) == Character.FORMAT.toInt()
            if (!blank && c !in BLANK_FILLERS) return true
            i += Character.charCount(c)
        }
        return false
    }

    private fun visibleText(span: KudosRichSpan): String = when (span) {
        is KudosRichSpan.Text -> span.text
        is KudosRichSpan.Link -> span.text
        is KudosRichSpan.Mention -> span.fullName
    }
}
