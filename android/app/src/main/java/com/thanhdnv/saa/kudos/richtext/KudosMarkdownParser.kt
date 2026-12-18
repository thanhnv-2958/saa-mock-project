package com.thanhdnv.saa.kudos.richtext

import com.thanhdnv.saa.kudos.richtext.KudosMarkdownSyntax.ESCAPABLE
import com.thanhdnv.saa.kudos.richtext.KudosMarkdownSyntax.ESCAPE
import com.thanhdnv.saa.kudos.richtext.KudosMarkdownSyntax.NUMBER_PREFIX
import com.thanhdnv.saa.kudos.richtext.KudosMarkdownSyntax.OPEN_ORDER
import com.thanhdnv.saa.kudos.richtext.KudosMarkdownSyntax.QUOTE_PREFIX
import com.thanhdnv.saa.kudos.richtext.KudosMarkdownSyntax.isBlank

/** ALG-008: total over any string. Block prefixes are read per line, then [InlineParser] reads the rest of the line. */
internal object KudosMarkdownParser {
    fun parse(markdown: String): KudosRichDoc {
        val blocks = ArrayList<KudosRichBlock>()
        for (line in markdown.split('\n')) {
            blocks += parseLine(line, inList = blocks.lastOrNull()?.kind == KudosBlockKind.Numbered)
        }
        return KudosRichDoc(blocks.dropLastWhile { it.spans.isEmpty() })
    }

    /** Only the first item of a list keeps its typed number; later items count up from it, whatever they say. */
    private fun parseLine(line: String, inList: Boolean): KudosRichBlock {
        val number = NUMBER_PREFIX.find(line)
        return when {
            line.startsWith(QUOTE_PREFIX) -> block(KudosBlockKind.Quote, line.substring(QUOTE_PREFIX.length))
            number != null -> {
                val start = if (inList) 1 else number.groupValues[1].toInt()
                block(KudosBlockKind.Numbered, line.substring(number.value.length), start)
            }
            else -> block(KudosBlockKind.Paragraph, line)
        }
    }

    private fun block(kind: KudosBlockKind, body: String, start: Int = 1) =
        KudosRichBlock(kind, InlineParser(body).parse(), start)
}

/**
 * Recursive descent over one line. A style opens only when its marker is followed by a non-space and a closer is found
 * on the same line (the closer's run must follow a non-space and the content must not be empty); otherwise the first marker
 * character is literal and parsing goes on one character later, so `5 * 3 * 2` and `**a*b*` keep all their text.
 * A failed attempt depends only on (position, marker, enclosing styles), so it is remembered and never retried.
 */
private class InlineParser(private val s: String) {
    private var i = 0
    private val failed = HashSet<Int>()

    fun parse(): List<KudosRichSpan> = normalizeSpans(parseUntil(null, emptySet(), 0).orEmpty())

    private fun parseUntil(closer: KudosMarker?, styles: Set<KudosInlineStyle>, contentStart: Int): List<KudosRichSpan>? {
        val spans = ArrayList<KudosRichSpan>()
        val text = StringBuilder()
        fun flush() {
            if (text.isNotEmpty()) spans += KudosRichSpan.Text(text.toString(), styles)
            text.clear()
        }
        while (i < s.length) {
            val c = s[i]
            if (closer != null && canClose(closer, contentStart)) {
                flush()
                i += closer.token.length
                return spans
            }
            val atom = when (c) {
                '@' -> readMention()
                '[' -> readLink(styles)
                else -> null
            }
            val styled = if (atom == null && (c == '*' || c == '~')) readStyled(styles) else null
            when {
                atom != null -> { flush(); spans += atom }
                styled != null -> { flush(); spans += styled }
                c == ESCAPE && i + 1 < s.length && s[i + 1] in ESCAPABLE -> { text.append(s[i + 1]); i += 2 }
                else -> { text.append(c); i++ }
            }
        }
        if (closer != null) return null
        flush()
        return spans
    }

    /** The marker follows non-empty content and the star or tilde run it sits in follows a non-space (`**a **` is no pair). */
    private fun canClose(closer: KudosMarker, contentStart: Int): Boolean {
        if (i <= contentStart || !s.startsWith(closer.token, i)) return false
        var runStart = i
        while (runStart > contentStart && s[runStart - 1] == s[i]) runStart--
        return !isBlank(s[runStart - 1])
    }

    private fun readStyled(styles: Set<KudosInlineStyle>): List<KudosRichSpan>? {
        val marker = OPEN_ORDER.firstOrNull { s.startsWith(it.token, i) } ?: return null
        val start = i
        val contentStart = start + marker.token.length
        if (marker.style in styles || contentStart >= s.length || isBlank(s[contentStart])) return null
        val key = (start * KudosMarker.entries.size + marker.ordinal) * 8 + styles.sumOf { 1 shl it.ordinal }
        if (key in failed) return null
        i = contentStart
        val inner = parseUntil(marker, styles + marker.style, contentStart)
        if (inner == null) {
            i = start
            failed += key
        }
        return inner
    }

    /** `[text](address)` with an allowed address; anything else leaves the "[" as text. */
    private fun readLink(styles: Set<KudosInlineStyle>): KudosRichSpan? {
        val label = readEscaped(i + 1, stopAt = ']', refuse = '[') ?: return null
        if (label.text.isEmpty() || label.end + 1 >= s.length || s[label.end + 1] != '(') return null
        val address = readEscaped(label.end + 2, stopAt = ')', refuse = null) ?: return null
        val url = address.text.trim()
        if (!KudosRichTextRules.isAllowedLinkUrl(url)) return null
        i = address.end + 1
        return KudosRichSpan.Link(label.text, url, styles)
    }

    /** `@[Full Name](uuid)`; the mention carries no style. */
    private fun readMention(): KudosRichSpan? {
        if (!s.startsWith("@[", i)) return null
        val name = readEscaped(i + 2, stopAt = ']', refuse = '[') ?: return null
        if (name.text.isEmpty() || !s.startsWith("](", name.end)) return null
        val close = s.indexOf(')', name.end + 2)
        if (close < 0) return null
        val id = s.substring(name.end + 2, close)
        if (!KudosMarkdownSyntax.isUuid(id)) return null
        i = close + 1
        return KudosRichSpan.Mention(name.text, id)
    }

    private class Scan(val text: String, val end: Int)

    /** Reads from [from] up to an unescaped [stopAt], undoing escapes; null at the end of the line or on [refuse]. */
    private fun readEscaped(from: Int, stopAt: Char, refuse: Char?): Scan? {
        val out = StringBuilder()
        var j = from
        while (j < s.length) {
            val c = s[j]
            when {
                c == stopAt -> return Scan(out.toString(), j)
                c == refuse -> return null
                c == ESCAPE && j + 1 < s.length && s[j + 1] in ESCAPABLE -> { out.append(s[j + 1]); j += 2 }
                else -> { out.append(c); j++ }
            }
        }
        return null
    }
}
