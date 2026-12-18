package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Shared look of formatted Kudo text (F007 DEC-021..DEC-023), used by the Write Kudo editor, the card message box and the detail
 * card. The design has no value for any of it, so nothing here is a Figma number: colours reuse the accent of the card hashtag line
 * (`tertiary`, KudosCardContent.HashtagLine), lengths reuse steps the screen already has (see each constant). Change a value here
 * and editor, card and detail follow.
 */

/** Left indent of a quote paragraph (first line and the rest). 16 = the toolbar icon size and the card gap of Write Kudo. */
val KudosQuoteIndent: TextUnit = 16.sp

/** Hanging indent of a numbered item: where the text starts, the "N. " prefix hangs before it. 24 = the toolbar tile size. */
val KudosNumberedIndent: TextUnit = 24.sp

/** Width of the quote's left accent bar. 4 = the dropdown row radius and the message-box padding already used on the Kudos screens. */
val KudosQuoteBarWidth: Dp = 4.dp

/**
 * The look tokens as one value, so a pure mapper can take it as a parameter: [linkSpanStyle] accent + underline (a link),
 * [mentionSpanStyle] accent (a mention; tapping it does nothing), the indents, and the quote bar. Colours follow the theme.
 */
@Immutable
data class KudosRichTextStyle(
    val linkSpanStyle: SpanStyle,
    val mentionSpanStyle: SpanStyle,
    val numberedIndent: TextUnit = KudosNumberedIndent,
    val quoteIndent: TextUnit = KudosQuoteIndent,
    val quoteBarWidth: Dp = KudosQuoteBarWidth,
    val quoteBarColor: Color,
)

/** The tokens for a colour scheme: the accent is `tertiary`, the colour of "#hashtag" on the Kudos card. */
fun kudosRichTextStyle(colors: ColorScheme): KudosRichTextStyle = KudosRichTextStyle(
    linkSpanStyle = SpanStyle(color = colors.tertiary, textDecoration = TextDecoration.Underline),
    mentionSpanStyle = SpanStyle(color = colors.tertiary),
    quoteBarColor = colors.tertiary,
)

@Composable
fun rememberKudosRichTextStyle(): KudosRichTextStyle {
    val colors = MaterialTheme.colorScheme
    return remember(colors) { kudosRichTextStyle(colors) }
}

/**
 * Draws one accent bar at the left edge of the text per quote paragraph. [quoteLines] are the text offset ranges (inclusive) of the
 * quote paragraphs; the bar spans from the top of the paragraph's first line to the bottom of its last one, read from [layout]
 * (the `onTextLayout` result of the text). Offsets past the text are clamped; nothing is drawn while [layout] is null.
 */
@Composable
fun Modifier.drawKudosQuoteBars(
    layout: TextLayoutResult?,
    quoteLines: List<IntRange>,
    style: KudosRichTextStyle = rememberKudosRichTextStyle(),
): Modifier {
    if (layout == null || quoteLines.isEmpty()) return this
    val barWidthPx = with(LocalDensity.current) { style.quoteBarWidth.toPx() }
    return drawBehind {
        kudosQuoteBarLineRanges(layout, quoteLines).forEach { lines ->
            val top = layout.getLineTop(lines.first)
            drawRect(style.quoteBarColor, Offset(0f, top), Size(barWidthPx, layout.getLineBottom(lines.last) - top))
        }
    }
}

/**
 * The laid-out line ranges (first..last line index) the quote bars cover. With `maxLines` the layout ends before the text does,
 * so offsets are clamped to the last laid-out line and a quote that starts past it gets no bar.
 */
internal fun kudosQuoteBarLineRanges(layout: TextLayoutResult, quoteLines: List<IntRange>): List<IntRange> {
    if (layout.lineCount == 0) return emptyList()
    val lastLine = layout.lineCount - 1
    val lastOffset = (layout.getLineEnd(lastLine) - 1).coerceAtLeast(0)
    return quoteLines.mapNotNull { range ->
        if (range.first > lastOffset) return@mapNotNull null
        val first = layout.getLineForOffset(range.first.coerceAtLeast(0))
        val end = layout.getLineForOffset(range.last.coerceIn(range.first.coerceAtLeast(0), lastOffset))
        first..end
    }
}
