package com.thanhdnv.saa.kudos.richtext

import com.thanhdnv.saa.kudos.richtext.KudosMarkdownSyntax.isBlank

/**
 * The canonical form of one block's spans, which is what both directions of the codec produce:
 * - no empty text, no link without text, no line breaks inside a span;
 * - a link whose address fails [KudosRichTextRules.isAllowedLinkUrl] and a mention whose id is not a uuid become
 *   plain text (the serializer never writes what the parser would refuse), and link addresses are trimmed;
 * - adjacent text with the same styles is one span;
 * - styled text never starts or ends with whitespace (an opening marker may not be followed by a space nor a closing
 *   one preceded by one), so edge whitespace moves out of the markers into plain text.
 */
internal fun normalizeSpans(spans: List<KudosRichSpan>): List<KudosRichSpan> {
    val cleaned = spans.mapNotNull(::cleanSpan)
    return mergeText(trimStyledEdges(mergeText(cleaned)))
}

private fun cleanSpan(span: KudosRichSpan): KudosRichSpan? = when (span) {
    is KudosRichSpan.Text -> single(span.text).takeIf { it.isNotEmpty() }?.let { span.copy(text = it) }
    is KudosRichSpan.Link -> cleanLink(span)
    is KudosRichSpan.Mention -> cleanMention(span)
}

private fun cleanLink(link: KudosRichSpan.Link): KudosRichSpan? {
    val text = single(link.text)
    val url = link.url.trim()
    return when {
        text.isEmpty() -> null
        KudosRichTextRules.isAllowedLinkUrl(url) -> KudosRichSpan.Link(text, url, link.styles)
        else -> KudosRichSpan.Text(text, link.styles)
    }
}

private fun cleanMention(mention: KudosRichSpan.Mention): KudosRichSpan? {
    val name = single(mention.fullName)
    return when {
        name.isEmpty() -> null
        KudosMarkdownSyntax.isUuid(mention.sunnerId) -> KudosRichSpan.Mention(name, mention.sunnerId)
        else -> KudosRichSpan.Text("@$name", emptySet())
    }
}

private fun single(text: String) = if ('\n' in text) text.replace('\n', ' ') else text

private fun mergeText(spans: List<KudosRichSpan>): List<KudosRichSpan> {
    val out = ArrayList<KudosRichSpan>(spans.size)
    for (span in spans) {
        val last = out.lastOrNull()
        if (span is KudosRichSpan.Text && last is KudosRichSpan.Text && last.styles == span.styles) {
            out[out.lastIndex] = KudosRichSpan.Text(last.text + span.text, span.styles)
        } else {
            out += span
        }
    }
    return out
}

private fun trimStyledEdges(spans: List<KudosRichSpan>): List<KudosRichSpan> = spans.flatMap { span ->
    if (span !is KudosRichSpan.Text || span.styles.isEmpty()) return@flatMap listOf(span)
    val text = span.text
    val start = text.indexOfFirst { !isBlank(it) }
    if (start < 0) return@flatMap listOf(KudosRichSpan.Text(text, emptySet()))
    val end = text.indexOfLast { !isBlank(it) } + 1
    listOfNotNull(
        plain(text.substring(0, start)),
        KudosRichSpan.Text(text.substring(start, end), span.styles),
        plain(text.substring(end)),
    )
}

private fun plain(text: String) = if (text.isEmpty()) null else KudosRichSpan.Text(text, emptySet())

/** Spans normalised per [normalizeSpans]; [KudosRichBlock.orderedStart] kept only on the first item of a list, clamped. */
internal fun normalizeBlocks(blocks: List<KudosRichBlock>): List<KudosRichBlock> {
    var inList = false
    return blocks.map { block ->
        val numbered = block.kind == KudosBlockKind.Numbered
        val start = if (numbered && !inList) block.orderedStart.coerceIn(1, KUDOS_MAX_ORDERED_START) else 1
        inList = numbered
        KudosRichBlock(block.kind, normalizeSpans(block.spans), start)
    }
}
