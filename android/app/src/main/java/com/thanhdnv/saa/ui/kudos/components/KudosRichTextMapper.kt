package com.thanhdnv.saa.ui.kudos.components

import android.content.ActivityNotFoundException
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import com.thanhdnv.saa.kudos.richtext.KudosBlockKind
import com.thanhdnv.saa.kudos.richtext.KudosInlineStyle
import com.thanhdnv.saa.kudos.richtext.KudosMarkdownCodec
import com.thanhdnv.saa.kudos.richtext.KudosRichBlock
import com.thanhdnv.saa.kudos.richtext.KudosRichDoc
import com.thanhdnv.saa.kudos.richtext.KudosRichSpan
import com.thanhdnv.saa.kudos.richtext.KudosRichTextRules

/** The text of a Kudos message, the text offsets (inclusive) of its quote paragraphs for `drawKudosQuoteBars`, and [readText]. */
internal data class KudosRichText(val text: AnnotatedString, val quoteLines: List<IntRange>) {
    /**
     * What TalkBack reads and copies: [text] with a "\n" wherever the layout starts a new paragraph (the drawn text has none there,
     * so it would read "1. một2. hai") and without the empty-line marker; spans and links are kept. [text] itself when plain.
     */
    val readText: AnnotatedString = readAloud(text)
}

/** Gives an empty quote line, or an empty line between two formatted blocks, a line of its own (a zero-width space). */
private const val EMPTY_LINE = "\u200B"

/**
 * Stored Markdown (parsed by [KudosMarkdownCodec]) to the text of a card or detail message (F007 FR-353..FR-355, FR-610).
 * Pure, so a JVM test reads every span. A link is annotated only when [linkListener] is given (the detail card); without it the
 * link is only styled, so a tap on a compact card falls through to "open detail". A mention is coloured, never tappable.
 *
 * Plain blocks are joined by "\n" exactly as the stored lines were, so an old plain-text Kudos keeps its text and gets no span or
 * paragraph style. A numbered or quote block is a Compose paragraph (its own indent) and a paragraph ends its line by itself:
 * a "\n" there would add a blank line (measured on the A22), so no "\n" is written next to one.
 */
internal object KudosRichTextMapper {
    fun map(doc: KudosRichDoc, linkListener: LinkInteractionListener?, styles: KudosRichTextStyle): KudosRichText {
        val quoteLines = ArrayList<IntRange>()
        val blocks = doc.blocks
        fun plain(index: Int) = blocks.getOrNull(index)?.kind == KudosBlockKind.Paragraph
        val text = buildAnnotatedString {
            var number = 0 // the number of the previous item of the current list, 0 outside a list
            blocks.forEachIndexed { index, block ->
                number = if (block.kind == KudosBlockKind.Numbered) (if (number == 0) block.orderedStart else number + 1) else 0
                val paragraph = paragraphStyle(block.kind, styles)
                if (paragraph != null) pushStyle(paragraph)
                if (block.kind == KudosBlockKind.Numbered) append("$number. ")
                val start = length
                block.spans.forEach { appendSpan(it, linkListener, styles) }
                val lonelyEmptyPlain = plain(index) && !plain(index - 1) && !plain(index + 1)
                if (block.spans.isEmpty() && (block.kind == KudosBlockKind.Quote || lonelyEmptyPlain)) append(EMPTY_LINE)
                if (block.kind == KudosBlockKind.Quote) quoteLines += start..maxOf(start, length - 1)
                if (paragraph != null) pop()
                if (plain(index) && plain(index + 1)) append('\n')
            }
        }
        return KudosRichText(text, quoteLines)
    }

    private fun paragraphStyle(kind: KudosBlockKind, styles: KudosRichTextStyle): ParagraphStyle? = when (kind) {
        KudosBlockKind.Paragraph -> null
        KudosBlockKind.Numbered -> ParagraphStyle(textIndent = TextIndent(0.sp, styles.numberedIndent))
        KudosBlockKind.Quote -> ParagraphStyle(textIndent = TextIndent(styles.quoteIndent, styles.quoteIndent))
    }

    private fun AnnotatedString.Builder.appendSpan(span: KudosRichSpan, listener: LinkInteractionListener?, styles: KudosRichTextStyle) {
        when (span) {
            is KudosRichSpan.Text -> styled(inlineStyle(span.styles)) { append(span.text) }
            is KudosRichSpan.Mention -> withStyle(styles.mentionSpanStyle) { append("@${span.fullName}") }
            is KudosRichSpan.Link -> styled(inlineStyle(span.styles)) {
                when {
                    !KudosRichTextRules.isAllowedLinkUrl(span.url) -> append(span.text)
                    listener == null -> withStyle(styles.linkSpanStyle) { append(span.text) }
                    else -> withLink(LinkAnnotation.Url(span.url, TextLinkStyles(styles.linkSpanStyle), listener)) { append(span.text) }
                }
            }
        }
    }

    private fun AnnotatedString.Builder.styled(style: SpanStyle?, block: AnnotatedString.Builder.() -> Unit) {
        if (style == null) block() else withStyle(style) { block() }
    }

    private fun inlineStyle(styles: Set<KudosInlineStyle>): SpanStyle? = if (styles.isEmpty()) null else SpanStyle(
        fontWeight = if (KudosInlineStyle.Bold in styles) FontWeight.Bold else null,
        fontStyle = if (KudosInlineStyle.Italic in styles) FontStyle.Italic else null,
        textDecoration = if (KudosInlineStyle.Strike in styles) TextDecoration.LineThrough else null,
    )
}

/** One line per laid-out paragraph: a styled block and the plain text between two of them each start on a line of their own. */
private fun readAloud(text: AnnotatedString): AnnotatedString {
    val breaks = text.paragraphStyles.flatMap { listOf(it.start, it.end) }.filter { it in 1 until text.length }.toSortedSet()
    if (breaks.isEmpty()) return text
    return buildAnnotatedString {
        var from = 0
        (breaks + text.length).forEach { to ->
            if (from > 0) append('\n')
            val part = text.subSequence(from, to)
            if (part.text != EMPTY_LINE) append(part)
            from = to
        }
    }
}

/** Opens [url] through [openUri] when it is an allowed http(s) address (FR-610); no browser or a bad address is a no-op, never a crash. */
internal fun openKudosLink(url: String, openUri: (String) -> Unit) {
    if (!KudosRichTextRules.isAllowedLinkUrl(url)) return
    try {
        openUri(url)
    } catch (_: ActivityNotFoundException) {
        // no app can show the address: nothing to do
    } catch (_: IllegalArgumentException) {
        // the platform refused the address: nothing to do
    }
}

/** Outermost, so it replaces the text the `Text` itself gives its node; plain text keeps it (and its node) as it was. */
private fun Modifier.readAs(rich: KudosRichText): Modifier =
    if (rich.readText === rich.text) this else semantics { text = rich.readText }

internal fun kudosLinkListener(openUri: (String) -> Unit) =
    LinkInteractionListener { link -> (link as? LinkAnnotation.Url)?.let { openKudosLink(it.url, openUri) } }

/**
 * The message of a Kudos card: today's `Text` (10/14, on-primary, Justify, [maxLines], ellipsis) over the formatted content.
 * Links are tappable only when [linksClickable] (the detail card); quote bars are drawn behind the text from its layout.
 * A screen reader gets [KudosRichText.readText], one line per drawn line; what is drawn is [KudosRichText.text] unchanged.
 */
@Composable
internal fun KudosMessageText(content: String, linksClickable: Boolean, maxLines: Int) {
    val styles = rememberKudosRichTextStyle()
    val uriHandler = LocalUriHandler.current
    val doc = remember(content) { KudosMarkdownCodec.parse(content) }
    val listener = if (linksClickable) remember(uriHandler) { kudosLinkListener(uriHandler::openUri) } else null
    val rich = remember(doc, listener, styles) { KudosRichTextMapper.map(doc, listener, styles) }
    var layout by remember(rich) { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text = rich.text,
        modifier = Modifier.drawKudosQuoteBars(layout, rich.quoteLines, styles).readAs(rich),
        style = kudosText(10.sp, 14.sp),
        color = MaterialTheme.colorScheme.onPrimary,
        textAlign = TextAlign.Justify,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { if (rich.quoteLines.isNotEmpty()) layout = it },
    )
}
