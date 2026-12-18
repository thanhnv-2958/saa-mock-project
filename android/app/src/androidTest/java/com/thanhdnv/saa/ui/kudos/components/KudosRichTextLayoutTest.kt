package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.thanhdnv.saa.kudos.richtext.KudosMarkdownCodec
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * F007 phase 07: the real Compose text layout (no Activity, so it also runs on a locked device) of what [KudosRichTextMapper]
 * builds. A paragraph style must not add a blank line between blocks, and plain text must keep its own lines.
 */
@RunWith(AndroidJUnit4::class)
class KudosRichTextLayoutTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val measurer = TextMeasurer(createFontFamilyResolver(context), Density(context), LayoutDirection.Ltr)
    private val styles = kudosRichTextStyle(lightColorScheme())

    private fun lines(markdown: String, maxWidthPx: Int = 4000): Int {
        val text = KudosRichTextMapper.map(KudosMarkdownCodec.parse(markdown), null, styles).text
        val style = TextStyle(fontSize = 10.sp, lineHeight = 14.sp)
        return measurer.measure(text, style, constraints = Constraints(maxWidth = maxWidthPx)).lineCount
    }

    @Test
    fun plainTextKeepsItsLinesIncludingTheBlankOne() {
        assertEquals(4, lines("một\nhai\n\nba"))
    }

    @Test
    fun everyBlockOfAMixedDocumentIsOneLine() {
        assertEquals(5, lines("1. a\n2. b\nthường\n> trích\ncuối"))
        assertEquals(3, lines("> một\n> hai\n> ba"))
        assertEquals(3, lines("1. một\n2. hai\n3. ba"))
        assertEquals(2, lines("thường\n> trích"))
        assertEquals(2, lines("1. a\nthường"))
    }

    @Test
    fun aBlankLineBetweenFormattedBlocksStaysOneBlankLine() {
        assertEquals(3, lines("1. a\n\n> q"))
    }

    /** The compact card lays out only 3 lines: a quote past them must get no bar, and one cut by them ends on the last line. */
    @Test
    fun quoteBarsStayInsideACardCutToThreeLines() {
        val rich = KudosRichTextMapper.map(KudosMarkdownCodec.parse("một\nhai\n> ba\nbốn\n> năm"), null, styles)
        val layout = measurer.measure(
            rich.text, TextStyle(fontSize = 10.sp, lineHeight = 14.sp), overflow = TextOverflow.Ellipsis, maxLines = 3,
            constraints = Constraints(maxWidth = 4000),
        )
        assertEquals(listOf(2..2), kudosQuoteBarLineRanges(layout, rich.quoteLines))
    }
}
