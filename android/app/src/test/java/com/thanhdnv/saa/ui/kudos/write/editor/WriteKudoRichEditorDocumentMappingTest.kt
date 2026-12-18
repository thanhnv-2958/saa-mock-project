package com.thanhdnv.saa.ui.kudos.write.editor

import com.mohamedrejeb.richeditor.annotation.ExperimentalRichTextApi
import com.mohamedrejeb.richeditor.document.RichTextBlock
import com.mohamedrejeb.richeditor.document.RichTextBlockType
import com.mohamedrejeb.richeditor.document.RichTextDocument
import com.mohamedrejeb.richeditor.document.RichTextSpanMark
import com.thanhdnv.saa.kudos.richtext.KudosBlockKind
import com.thanhdnv.saa.kudos.richtext.KudosInlineStyle.Bold
import com.thanhdnv.saa.kudos.richtext.KudosInlineStyle.Italic
import com.thanhdnv.saa.kudos.richtext.KudosInlineStyle.Strike
import com.thanhdnv.saa.kudos.richtext.KudosMarkdownCodec
import com.thanhdnv.saa.kudos.richtext.KudosRichBlock
import com.thanhdnv.saa.kudos.richtext.KudosRichDoc
import com.thanhdnv.saa.kudos.richtext.KudosRichSpan
import org.junit.Assert.assertEquals
import org.junit.Test

/** F007 A14-A16, ALG-007: the editor library's document <-> KudosRichDoc, both directions and through the Markdown codec. */
@OptIn(ExperimentalRichTextApi::class)
class WriteKudoRichEditorDocumentMappingTest {
    private val sunner = "3f2b8c1e-9a4d-4e6b-8c2f-1a2b3c4d5e6f"
    private val ordered = RichTextBlockType.ListItem(ordered = true)

    private fun doc(vararg blocks: RichTextBlock) = RichTextDocument(blocks.toList())

    private fun paragraph(vararg spans: KudosRichSpan) = KudosRichBlock(KudosBlockKind.Paragraph, spans.toList())

    private fun text(text: String, vararg styles: com.thanhdnv.saa.kudos.richtext.KudosInlineStyle) =
        KudosRichSpan.Text(text, styles.toSet())

    @Test
    fun boldItalicAndStrikeMarksBecomeStyledText() {
        val library = doc(
            RichTextBlock(
                "Cảm ơn bạn",
                spans = listOf(RichTextSpanMark.Bold(0..2), RichTextSpanMark.Italic(7..9), RichTextSpanMark.Strikethrough(7..9)),
            ),
        )

        val kudos = library.toKudosRichDoc()

        assertEquals(KudosRichDoc(listOf(paragraph(text("Cảm", Bold), text(" ơn "), text("bạn", Italic, Strike)))), kudos)
        assertEquals("**Cảm** ơn *~~bạn~~*", KudosMarkdownCodec.serialize(kudos))
    }

    @Test
    fun linkMarkBecomesLinkSpanAndKeepsTheStylesInsideIt() {
        val library = doc(
            RichTextBlock(
                "xem tại đây",
                spans = listOf(RichTextSpanMark.Bold(8..10), RichTextSpanMark.Link(4..10, "https://a.vn")),
            ),
        )

        val kudos = library.toKudosRichDoc()

        val expected = paragraph(
            text("xem "),
            KudosRichSpan.Link("tại ", "https://a.vn", emptySet()),
            KudosRichSpan.Link("đây", "https://a.vn", setOf(Bold)),
        )
        assertEquals(KudosRichDoc(listOf(expected)), kudos)
    }

    @Test
    fun mentionTokenDropsTheBoldAndColourMarksTheLibraryBakesOverIt() {
        // "Cảm ơn " is 7 UTF-16 units, "@Nguyễn An" 10: the token covers 7..16, as insertToken leaves it.
        val library = doc(
            RichTextBlock(
                "Cảm ơn @Nguyễn An nhé",
                spans = listOf(
                    RichTextSpanMark.Bold(7..16),
                    RichTextSpanMark.TextColor(7..16, 0xFFFFEA9E),
                    RichTextSpanMark.Token(7..16, KudosMentionTriggerId, sunner, "@Nguyễn An"),
                ),
            ),
        )

        val kudos = library.toKudosRichDoc()

        assertEquals(KudosRichDoc(listOf(paragraph(text("Cảm ơn "), KudosRichSpan.Mention("Nguyễn An", sunner), text(" nhé")))), kudos)
        assertEquals("Cảm ơn @[Nguyễn An]($sunner) nhé", KudosMarkdownCodec.serialize(kudos))
    }

    @Test
    fun orderedItemsBecomeNumberedBlocksAndOnlyTheFirstItemKeepsItsStartNumber() {
        val library = doc(
            RichTextBlock("năm", type = RichTextBlockType.ListItem(ordered = true, startNumber = 5)),
            RichTextBlock("sáu", type = ordered),
            RichTextBlock("giữa"),
            RichTextBlock("một", type = ordered),
        )

        val kudos = library.toKudosRichDoc()

        assertEquals(
            listOf(5 to KudosBlockKind.Numbered, 1 to KudosBlockKind.Numbered, 1 to KudosBlockKind.Paragraph, 1 to KudosBlockKind.Numbered),
            kudos.blocks.map { it.orderedStart to it.kind },
        )
        assertEquals("5. năm\n6. sáu\ngiữa\n1. một", KudosMarkdownCodec.serialize(kudos))
    }

    @Test
    fun quoteIndentIsAQuoteAndUnsupportedBlocksStayPlainParagraphs() {
        val library = doc(
            RichTextBlock("trích", textIndent = KudosQuoteTextIndent),
            RichTextBlock("chấm", type = RichTextBlockType.ListItem(ordered = false)),
            RichTextBlock("thường"),
        )

        val kudos = library.toKudosRichDoc()

        assertEquals(listOf(KudosBlockKind.Quote, KudosBlockKind.Paragraph, KudosBlockKind.Paragraph), kudos.blocks.map { it.kind })
        assertEquals("> trích\nchấm\nthường", KudosMarkdownCodec.serialize(kudos))
    }

    @Test
    fun modelBuildsTheLibraryShapesTheEditorNeeds() {
        val kudos = KudosRichDoc(
            listOf(
                paragraph(text("Gửi "), KudosRichSpan.Mention("Nguyễn An", sunner)),
                KudosRichBlock(KudosBlockKind.Quote, listOf(text("dẫn", Italic))),
                KudosRichBlock(KudosBlockKind.Numbered, listOf(text("ba")), orderedStart = 3),
                KudosRichBlock(KudosBlockKind.Numbered, listOf(KudosRichSpan.Link("bốn", "https://a.vn", setOf(Strike)))),
            ),
        )

        val expected = doc(
            RichTextBlock("Gửi @Nguyễn An", spans = listOf(RichTextSpanMark.Token(4..13, KudosMentionTriggerId, sunner, "@Nguyễn An"))),
            RichTextBlock("dẫn", spans = listOf(RichTextSpanMark.Italic(0..2)), textIndent = KudosQuoteTextIndent),
            RichTextBlock("ba", type = RichTextBlockType.ListItem(ordered = true, startNumber = 3)),
            RichTextBlock(
                "bốn",
                type = ordered,
                spans = listOf(RichTextSpanMark.Strikethrough(0..2), RichTextSpanMark.Link(0..2, "https://a.vn")),
            ),
        )
        assertEquals(expected, kudos.toRichTextDocument())
    }

    @Test
    fun everyMarkdownKindSurvivesCodecToLibraryAndBack() {
        val markdown = listOf(
            "**Cảm** *ơn* ~~bạn~~ ***~~đậm nghiêng gạch~~***",
            "xem [tại đây](https://a.vn) và **[đậm](http://b.vn)**",
            "gửi @[Nguyễn An]($sunner) nhé",
            "> trích *dẫn*",
            "3. ba",
            "4. bốn",
            "",
            "1\\. không phải danh sách \\*sao\\*",
            "hết",
        ).joinToString("\n")
        val kudos = KudosMarkdownCodec.parse(markdown)

        val back = kudos.toRichTextDocument().toKudosRichDoc()

        assertEquals(kudos, back)
        assertEquals(markdown, KudosMarkdownCodec.serialize(back))
    }

    @Test
    fun emptyContentIsOneEmptyLibraryParagraphAndEmptyMarkdown() {
        assertEquals(RichTextDocument.empty(), KudosRichDoc(emptyList()).toRichTextDocument())
        assertEquals(RichTextDocument.empty(), KudosMarkdownCodec.parse("").toRichTextDocument())
        assertEquals("", KudosMarkdownCodec.serialize(RichTextDocument.empty().toKudosRichDoc()))
    }

    // compose-rich-editor 1.3.0 appends U+200B (EmptyLineAnchor) to the input buffer of an empty last paragraph; it is no content.
    @Test
    fun aParagraphHoldingOnlyAZeroWidthSpaceIsAnEmptyParagraph() {
        val kudos = doc(RichTextBlock("\u200B")).toKudosRichDoc()

        assertEquals(KudosRichDoc(listOf(paragraph())), kudos)
        assertEquals("", KudosMarkdownCodec.serialize(kudos).trim())
    }

    @Test
    fun aZeroWidthSpaceInsideStyledTextIsDroppedWithoutShiftingTheOtherMarks() {
        // "ab\u200Bc dé": Bold covers "ab\u200Bc" (0..3), Italic covers "dé" (5..6).
        val library = doc(
            RichTextBlock("ab\u200Bc dé", spans = listOf(RichTextSpanMark.Bold(0..3), RichTextSpanMark.Italic(5..6))),
        )

        val kudos = library.toKudosRichDoc()

        assertEquals(KudosRichDoc(listOf(paragraph(text("abc", Bold), text(" "), text("dé", Italic)))), kudos)
        assertEquals("**abc** *dé*", KudosMarkdownCodec.serialize(kudos))
    }

    @Test
    fun aMentionAfterAZeroWidthSpaceKeepsItsNameAndId() {
        val library = doc(
            RichTextBlock(
                "\u200Bgửi @Nguyễn An",
                spans = listOf(RichTextSpanMark.Token(5..14, KudosMentionTriggerId, sunner, "@Nguyễn An")),
            ),
        )

        assertEquals(
            KudosRichDoc(listOf(paragraph(text("gửi "), KudosRichSpan.Mention("Nguyễn An", sunner)))),
            library.toKudosRichDoc(),
        )
    }
}
