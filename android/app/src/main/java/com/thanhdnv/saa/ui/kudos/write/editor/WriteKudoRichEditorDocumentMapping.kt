@file:OptIn(ExperimentalRichTextApi::class)

package com.thanhdnv.saa.ui.kudos.write.editor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.style.TextIndent
import com.mohamedrejeb.richeditor.annotation.ExperimentalRichTextApi
import com.mohamedrejeb.richeditor.document.RichTextBlock
import com.mohamedrejeb.richeditor.document.RichTextBlockType
import com.mohamedrejeb.richeditor.document.RichTextDocument
import com.mohamedrejeb.richeditor.document.RichTextSpanMark
import com.mohamedrejeb.richeditor.model.RichTextFeature
import com.thanhdnv.saa.kudos.richtext.KUDOS_MAX_ORDERED_START
import com.thanhdnv.saa.kudos.richtext.KudosBlockKind
import com.thanhdnv.saa.kudos.richtext.KudosInlineStyle
import com.thanhdnv.saa.kudos.richtext.KudosRichBlock
import com.thanhdnv.saa.kudos.richtext.KudosRichDoc
import com.thanhdnv.saa.kudos.richtext.KudosRichSpan
import com.thanhdnv.saa.ui.kudos.components.KudosQuoteIndent

/*
 * The editor library's document (compose-rich-editor 1.3.0, experimental API) <-> KudosRichDoc, the model the Markdown codec reads
 * and writes (F007 A14-A16, ALG-007). Only this file and WriteKudoRichEditorAdapter.kt may import the library. Mark ranges in the
 * library document are block-local and inclusive; a block's text never holds a list prefix.
 */

/** Id of the "@" trigger, so also the `trigger` of every mention Token in the document. */
internal const val KudosMentionTriggerId = "mention"

/**
 * The library features the editor keeps; `setRichTextDocument` drops every other mark and block type. A quote is a paragraph indent,
 * hence ParagraphStyle; TextColor stays out, so the colour `insertToken` bakes into a token is never kept.
 */
internal val KudosEditorFeatures = setOf(
    RichTextFeature.Bold, RichTextFeature.Italic, RichTextFeature.Strikethrough, RichTextFeature.Link,
    RichTextFeature.Token, RichTextFeature.OrderedList, RichTextFeature.ParagraphStyle,
)

/** The library has no quote block: a quote is a plain paragraph carrying this indent (FR-322, KudosQuoteIndent on both lines). */
internal val KudosQuoteTextIndent = TextIndent(firstLine = KudosQuoteIndent, restLine = KudosQuoteIndent)

internal val KudosQuoteParagraphStyle = ParagraphStyle(textIndent = KudosQuoteTextIndent)

/*
 * The editor's raw text (its annotatedString) joins paragraphs with ONE space, not '\n', and carries one paragraph-style range per
 * paragraph: the separator ends the earlier range, an empty last paragraph is a zero-length range. Never parse that text for content.
 */

/** Start offset of the paragraph holding [offset]. */
internal fun AnnotatedString.paragraphStartAt(offset: Int): Int =
    paragraphStyles.filter { it.start <= offset }.maxOfOrNull { it.start } ?: 0

/** Inclusive offset ranges of the quote paragraphs. */
internal fun AnnotatedString.quoteParagraphRanges(): List<IntRange> =
    paragraphStyles.filter { it.item.textIndent == KudosQuoteTextIndent }.map { it.start..maxOf(it.start, it.end - 1) }

/** D032: [caret] starts an empty quote paragraph right under another empty quote paragraph. */
internal fun AnnotatedString.isSecondEmptyQuoteLineAt(caret: Int): Boolean {
    val paragraphs = paragraphStyles.sortedBy { it.start }
    val index = paragraphs.indexOfLast { it.start <= caret }
    if (index < 1 || paragraphs[index].start != caret) return false
    return paragraphs.subList(index - 1, index + 1).all {
        it.item.textIndent == KudosQuoteTextIndent && it.end - it.start <= 1 && text.substring(it.start, it.end).isBlank()
    }
}

/**
 * Library document -> model. An ordered item is Numbered (its nesting depth is dropped: the model has one level), a paragraph with
 * [KudosQuoteTextIndent] is a Quote, anything else a Paragraph. Only the first item of a run carries its start number. A mention
 * Token keeps no style: the Bold and TextColor marks `insertToken` bakes over it, and any other mark there, are dropped.
 */
internal fun RichTextDocument.toKudosRichDoc(): KudosRichDoc {
    var inList = false
    return KudosRichDoc(
        blocks.map { block ->
            val kind = block.kudosKind()
            val firstItemStart = (block.type as? RichTextBlockType.ListItem)?.startNumber ?: 1
            val start = if (kind == KudosBlockKind.Numbered && !inList) firstItemStart.coerceIn(1, KUDOS_MAX_ORDERED_START) else 1
            inList = kind == KudosBlockKind.Numbered
            KudosRichBlock(kind, block.kudosSpans(), start)
        },
    )
}

/**
 * Model -> library document, for seeding the editor. A mention becomes a Token labelled "@Full Name" (the library wants the
 * trigger character in front); its look comes from the registered trigger, not from marks. An empty model is one empty paragraph.
 */
internal fun KudosRichDoc.toRichTextDocument(): RichTextDocument {
    if (blocks.isEmpty()) return RichTextDocument.empty()
    var inList = false
    return RichTextDocument(
        blocks.map { block ->
            val numbered = block.kind == KudosBlockKind.Numbered
            val startNumber = block.orderedStart.takeIf { numbered && !inList && it != 1 }
            inList = numbered
            libraryBlock(block, startNumber)
        },
    )
}

private fun RichTextBlock.kudosKind(): KudosBlockKind = when (val blockType = type) {
    is RichTextBlockType.ListItem -> if (blockType.ordered) KudosBlockKind.Numbered else KudosBlockKind.Paragraph
    else -> if (textIndent == KudosQuoteTextIndent) KudosBlockKind.Quote else KudosBlockKind.Paragraph
}

/** compose-rich-editor 1.3.0 puts U+200B (EmptyLineAnchor) in the input buffer of an empty last paragraph: never content. */
internal fun String.withoutZeroWidthSpace(): String = replace("\u200B", "")

/** Cuts the text at every mark edge, dropping U+200B; each piece takes the styles and link covering it, a token piece becomes one mention. */
private fun RichTextBlock.kudosSpans(): List<KudosRichSpan> {
    val tokens = spans.filterIsInstance<RichTextSpanMark.Token>()
    val links = spans.filterIsInstance<RichTextSpanMark.Link>()
    val cuts = sortedSetOf(0, text.length)
    spans.filter { it.inlineStyle() != null || it is RichTextSpanMark.Link || it is RichTextSpanMark.Token }
        .forEach { cuts += it.range.first; cuts += it.range.last + 1 }
    val out = ArrayList<KudosRichSpan>()
    cuts.zipWithNext { from, until ->
        val token = tokens.firstOrNull { from in it.range }
        when {
            token != null -> if (from == token.range.first) out += token.toSpan(text.substring(token.range).withoutZeroWidthSpace())
            else -> {
                val styles = spans.filter { from in it.range }.mapNotNullTo(HashSet()) { it.inlineStyle() }
                val piece = text.substring(from, until).withoutZeroWidthSpace()
                if (piece.isNotEmpty()) {
                    out.appendMerged(links.firstOrNull { from in it.range }?.let { KudosRichSpan.Link(piece, it.url, styles) }
                        ?: KudosRichSpan.Text(piece, styles))
                }
            }
        }
    }
    return out
}

private fun RichTextSpanMark.Token.toSpan(shown: String): KudosRichSpan =
    if (trigger == KudosMentionTriggerId) KudosRichSpan.Mention(label.removePrefix("@"), id) else KudosRichSpan.Text(shown, emptySet())

private fun RichTextSpanMark.inlineStyle(): KudosInlineStyle? = when (this) {
    is RichTextSpanMark.Bold -> KudosInlineStyle.Bold
    is RichTextSpanMark.Italic -> KudosInlineStyle.Italic
    is RichTextSpanMark.Strikethrough -> KudosInlineStyle.Strike
    else -> null
}

/** Joins a piece to the previous one when both are text (or both link to the same address) with the same styles. */
private fun MutableList<KudosRichSpan>.appendMerged(span: KudosRichSpan) {
    val last = lastOrNull()
    val merged = when {
        last is KudosRichSpan.Text && span is KudosRichSpan.Text && last.styles == span.styles ->
            KudosRichSpan.Text(last.text + span.text, span.styles)
        last is KudosRichSpan.Link && span is KudosRichSpan.Link && last.url == span.url && last.styles == span.styles ->
            KudosRichSpan.Link(last.text + span.text, span.url, span.styles)
        else -> null
    }
    if (merged == null) add(span) else set(lastIndex, merged)
}

private fun libraryBlock(block: KudosRichBlock, startNumber: Int?): RichTextBlock {
    val text = StringBuilder()
    val marks = ArrayList<RichTextSpanMark>()
    block.spans.forEach { span ->
        val from = text.length
        when (span) {
            is KudosRichSpan.Text -> text.append(span.text)
            is KudosRichSpan.Link -> text.append(span.text)
            is KudosRichSpan.Mention -> text.append('@').append(span.fullName)
        }
        val range = from until text.length
        if (range.isEmpty()) return@forEach
        when (span) {
            is KudosRichSpan.Text -> marks += styleMarks(span.styles, range)
            is KudosRichSpan.Link -> marks += styleMarks(span.styles, range) + RichTextSpanMark.Link(range, span.url)
            is KudosRichSpan.Mention ->
                marks += RichTextSpanMark.Token(range, KudosMentionTriggerId, span.sunnerId, "@${span.fullName}")
        }
    }
    val type = if (block.kind == KudosBlockKind.Numbered) {
        RichTextBlockType.ListItem(ordered = true, startNumber = startNumber)
    } else {
        RichTextBlockType.Paragraph
    }
    val indent = KudosQuoteTextIndent.takeIf { block.kind == KudosBlockKind.Quote }
    return RichTextBlock(text.toString(), type, marks, textIndent = indent)
}

private fun styleMarks(styles: Set<KudosInlineStyle>, range: IntRange): List<RichTextSpanMark> =
    KudosInlineStyle.entries.filter { it in styles }.map { style ->
        when (style) {
            KudosInlineStyle.Bold -> RichTextSpanMark.Bold(range)
            KudosInlineStyle.Italic -> RichTextSpanMark.Italic(range)
            KudosInlineStyle.Strike -> RichTextSpanMark.Strikethrough(range)
        }
    }
