package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import com.thanhdnv.saa.kudos.richtext.KudosMarkdownCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/**
 * F007 phase 08: what TalkBack reads (and copies) of a Kudos message. The drawn text has no "\n" next to a list item or a quote
 * line (a paragraph ends its line by itself), so it reads "1. một2. hai"; the read text has one line per drawn line instead.
 */
class KudosRichTextReadAloudTest {
    private val styles = kudosRichTextStyle(lightColorScheme())

    private fun map(markdown: String, listener: LinkInteractionListener? = null) =
        KudosRichTextMapper.map(KudosMarkdownCodec.parse(markdown), listener, styles)

    @Test
    fun listItemsAndQuoteLinesAreReadOnTheirOwnLinesWhileTheDrawnTextIsUnchanged() {
        val list = map("1. một\n2. hai")

        assertEquals("1. một2. hai", list.text.text)
        assertEquals("1. một\n2. hai", list.readText.text)
        assertEquals("thường\ntrích\ncuối", map("thường\n> trích\ncuối").readText.text)
        assertEquals("a\nb\n1. c\nd", map("a\nb\n1. c\nd").readText.text)
    }

    @Test
    fun emptyLinesAreReadAsEmptyLinesNotAsTheirInvisibleMarker() {
        assertEquals("\nsau", map("> \nsau").readText.text)
        assertEquals("1. a\n\nq", map("1. a\n\n> q").readText.text)
        assertEquals("1. a\n\nb", map("1. a\n\nb").readText.text)
    }

    @Test
    fun plainTextIsReadExactlyAsDrawn() {
        val plain = map("Dòng một\nDòng hai\n\nSau **dòng** trống")

        assertSame(plain.text, plain.readText)
    }

    @Test
    fun aLinkOfTheDetailStaysALinkInTheReadText() {
        val read = map("1. [trang](https://a.vn)\n2. hai", LinkInteractionListener { }).readText

        assertEquals("1. trang\n2. hai", read.text)
        val link = read.getLinkAnnotations(0, read.length).single()
        assertEquals(3 to 8, link.start to link.end)
        assertEquals("https://a.vn", (link.item as LinkAnnotation.Url).url)
    }
}
