package com.thanhdnv.saa.ui.kudos.components

import android.content.ActivityNotFoundException
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.thanhdnv.saa.kudos.richtext.KudosMarkdownCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** F007 SC-017 / US026: how stored Markdown becomes the text of a Kudos card (FR-353..FR-355, FR-610, BR-035). */
class KudosRichTextMapperTest {
    private val styles = kudosRichTextStyle(lightColorScheme())
    private val listener = LinkInteractionListener { }
    private val sunnerId = "11111111-2222-3333-4444-555555555555"

    private fun map(markdown: String, withListener: Boolean = false) =
        KudosRichTextMapper.map(KudosMarkdownCodec.parse(markdown), if (withListener) listener else null, styles)

    @Test
    fun boldAndItalicBecomeSpanStylesWithoutMarkers() {
        val text = map("**đậm** và *nghiêng* ***cả hai***").text

        assertEquals("đậm và nghiêng cả hai", text.text)
        val bold = text.spanStyles.filter { it.item.fontWeight == FontWeight.Bold }.map { it.start to it.end }
        val italic = text.spanStyles.filter { it.item.fontStyle == FontStyle.Italic }.map { it.start to it.end }
        assertEquals(listOf(0 to 3, 15 to 21), bold)
        assertEquals(listOf(7 to 14, 15 to 21), italic)
    }

    @Test
    fun strikeBecomesLineThrough() {
        val text = map("~~bỏ~~ giữ").text

        assertEquals("bỏ giữ", text.text)
        val struck = text.spanStyles.filter { it.item.textDecoration == TextDecoration.LineThrough }
        assertEquals(listOf(0 to 2), struck.map { it.start to it.end })
    }

    @Test
    fun linkIsAnnotatedOnlyWhenAListenerIsGiven() {
        val markdown = "xem [trang](https://a.vn) nhé"

        val tappable = map(markdown, withListener = true).text
        val compact = map(markdown).text

        assertEquals("xem trang nhé", tappable.text)
        val link = tappable.getLinkAnnotations(0, tappable.length).single()
        assertEquals(4, link.start)
        assertEquals(9, link.end)
        assertEquals("https://a.vn", (link.item as LinkAnnotation.Url).url)
        assertEquals(styles.linkSpanStyle, (link.item as LinkAnnotation.Url).styles?.style)
        assertEquals("xem trang nhé", compact.text)
        assertTrue(compact.getLinkAnnotations(0, compact.length).isEmpty())
        assertTrue("compact link is still styled", compact.spanStyles.any { it.start == 4 && it.end == 9 && it.item == styles.linkSpanStyle })
    }

    @Test
    fun linkKeepsItsInlineStyle() {
        val text = map("**[trang](https://a.vn)**", withListener = true).text

        assertTrue(text.spanStyles.any { it.item.fontWeight == FontWeight.Bold && it.start == 0 && it.end == 5 })
        assertEquals(1, text.getLinkAnnotations(0, text.length).size)
    }

    @Test
    fun unsafeLinkStaysLiteralTextWithNoAnnotation() {
        val markdown = "[x](javascript:alert(1))"

        val text = map(markdown, withListener = true).text

        assertEquals(markdown, text.text)
        assertTrue(text.getLinkAnnotations(0, text.length).isEmpty())
    }

    @Test
    fun mentionIsAccentColouredWithAtSignAndNotTappable() {
        val text = map("cảm ơn @[Nguyễn An]($sunnerId) nhé", withListener = true).text

        assertEquals("cảm ơn @Nguyễn An nhé", text.text)
        assertTrue(text.spanStyles.any { it.item == styles.mentionSpanStyle && it.start == 7 && it.end == 17 })
        assertTrue(text.getLinkAnnotations(0, text.length).isEmpty())
        assertTrue(text.getStringAnnotations(0, text.length).isEmpty())
    }

    @Test
    fun numberedItemsGetPrefixesFromTheTypedStart() {
        // a paragraph ends its own line, so no "\n" is written next to a numbered or quote block
        assertEquals("1. một2. hai", map("1. một\n2. hai").text.text)
        assertEquals("5. năm6. sáuhết1. lại", map("5. năm\n6. sáu\nhết\n1. lại").text.text)
        assertEquals("2024. năm", map("2024. năm").text.text)
    }

    @Test
    fun numberedItemsHangUnderTheirText() {
        val text = map("1. một\n2. hai\nhết").text

        assertEquals("1. một2. haihết", text.text)
        assertEquals(listOf(0 to 6, 6 to 12), text.paragraphStyles.map { it.start to it.end })
        text.paragraphStyles.forEach { assertEquals(styles.numberedIndent, it.item.textIndent?.restLine) }
    }

    @Test
    fun quoteLinesAreIndentedAndReportedAsInclusiveRanges() {
        val result = map("> trích\nthường\n> hai")

        assertEquals("tríchthườnghai", result.text.text)
        assertEquals(listOf(0..4, 11..13), result.quoteLines)
        result.text.paragraphStyles.forEach {
            assertEquals(styles.quoteIndent, it.item.textIndent?.firstLine)
            assertEquals(styles.quoteIndent, it.item.textIndent?.restLine)
        }
    }

    @Test
    fun emptyQuoteLineKeepsAOneCharacterRange() {
        val result = map("> \nsau")

        assertEquals("\u200Bsau", result.text.text)
        assertEquals(listOf(0..0), result.quoteLines)
    }

    @Test
    fun plainLinesAroundFormattedBlocksJoinOnlyWithEachOther() {
        assertEquals("a\nb1. cd", map("a\nb\n1. c\nd").text.text)
        assertEquals("1. a\u200Bq", map("1. a\n\n> q").text.text)
        assertEquals("1. a\nb", map("1. a\n\nb").text.text)
    }

    @Test
    fun oldPlainTextRendersIdentically() {
        val seeds = listOf(
            "Cảm ơn người em bình thường nhưng phi thường :D Cảm ơn sự chăm chỉ, cần mẫn của em đã tạo động lực rất nhiều cho team, " +
                "để luôn nhắc mình luôn phải nỗ lực hơn nữa trong công việc. <3 và cuộc sống...",
            "Dòng một\nDòng hai\n\nSau dòng trống",
            "5 * 3 * 2 = 30 và ** lẻ",
            "Cảm ơn #Dedicated và https://example.com/a?b=1 nhé (nhanh) [ngoặc] ~ ~",
            "Chúc mừng!",
        )
        seeds.forEach { seed ->
            val text = map(seed, withListener = true).text
            assertEquals(seed, text.text)
            assertTrue("no span style for: $seed", text.spanStyles.isEmpty())
            assertTrue("no paragraph style for: $seed", text.paragraphStyles.isEmpty())
            assertTrue("no link for: $seed", text.getLinkAnnotations(0, text.length).isEmpty())
        }
        assertTrue(seeds.all { map(it).quoteLines.isEmpty() })
        // an old text that happens to look like a list keeps its numbers and its three lines (KudosRichTextLayoutTest)
        assertEquals("1. một2. hai3. ba", map("1. một\n2. hai\n3. ba").text.text)
    }

    @Test
    fun openLinkOpensAllowedAddressesOnly() {
        val opened = mutableListOf<String>()

        openKudosLink("https://a.vn/x") { opened += it }
        openKudosLink("HTTP://a.vn") { opened += it }
        openKudosLink("javascript:alert(1)") { opened += it }
        openKudosLink("tel:112") { opened += it }

        assertEquals(listOf("https://a.vn/x", "HTTP://a.vn"), opened)
    }

    @Test
    fun openLinkNeverThrowsWhenNoAppCanHandleIt() {
        openKudosLink("https://a.vn") { throw ActivityNotFoundException() }
        openKudosLink("https://a.vn") { throw IllegalArgumentException("bad") }
    }
}
