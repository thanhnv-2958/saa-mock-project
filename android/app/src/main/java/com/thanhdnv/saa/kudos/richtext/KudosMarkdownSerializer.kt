package com.thanhdnv.saa.kudos.richtext

import com.thanhdnv.saa.kudos.richtext.KudosMarkdownSyntax.ESCAPE
import com.thanhdnv.saa.kudos.richtext.KudosMarkdownSyntax.NESTING
import com.thanhdnv.saa.kudos.richtext.KudosMarkdownSyntax.NUMBER_PREFIX
import com.thanhdnv.saa.kudos.richtext.KudosMarkdownSyntax.QUOTE_PREFIX

/** ALG-007. Linear in the content length; a span is wrapped on its own, so no style state crosses span borders. */
internal object KudosMarkdownSerializer {
    fun serialize(doc: KudosRichDoc): String {
        val blocks = normalizeBlocks(doc.blocks).dropLastWhile { it.spans.isEmpty() }
        var number = 0
        return blocks.withIndex().joinToString("\n") { (index, block) ->
            val continuesList = block.kind == KudosBlockKind.Numbered && blocks.getOrNull(index - 1)?.kind == block.kind
            number = if (continuesList) number + 1 else block.orderedStart
            val body = block.spans.joinToString("", transform = ::spanText)
            when (block.kind) {
                KudosBlockKind.Paragraph -> escapeLinePrefix(body)
                KudosBlockKind.Numbered -> "${minOf(number, KUDOS_MAX_ORDERED_START)}. $body"
                KudosBlockKind.Quote -> QUOTE_PREFIX + body
            }
        }
    }

    private fun spanText(span: KudosRichSpan): String = when (span) {
        is KudosRichSpan.Text -> wrap(span.styles, escape(span.text))
        is KudosRichSpan.Link -> wrap(span.styles, "[${escape(span.text)}](${escapeUrl(span.url)})")
        is KudosRichSpan.Mention -> "@[${escape(span.fullName)}](${span.sunnerId})"
    }

    /** Bold outermost, strike innermost: `***~~text~~***`. */
    private fun wrap(styles: Set<KudosInlineStyle>, body: String): String =
        NESTING.asReversed().fold(body) { acc, marker -> if (marker.style in styles) marker.token + acc + marker.token else acc }

    /** A plain paragraph that merely looks like a quote or a list item gets one backslash so it parses back as text. */
    private fun escapeLinePrefix(body: String): String = when {
        body.startsWith(QUOTE_PREFIX) -> ESCAPE + body
        else -> NUMBER_PREFIX.replace(body) { "${it.groupValues[1]}$ESCAPE. " }
    }

    /** Backslash before `\ * ~ [ ]` and before an "@" that is directly followed by "[" (ALG-007). */
    private fun escape(text: String): String = buildString(text.length + 8) {
        for ((i, c) in text.withIndex()) {
            if (c in "\\*~[]" || (c == '@' && text.getOrNull(i + 1) == '[')) append(ESCAPE)
            append(c)
        }
    }

    /** Inside the parentheses only the backslash and the closing parenthesis need protection. */
    private fun escapeUrl(url: String): String = buildString(url.length + 4) {
        for (c in url) {
            if (c == ESCAPE || c == ')') append(ESCAPE)
            append(c)
        }
    }
}
