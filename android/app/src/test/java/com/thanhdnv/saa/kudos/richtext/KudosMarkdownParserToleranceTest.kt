package com.thanhdnv.saa.kudos.richtext

import com.thanhdnv.saa.kudos.richtext.KudosBlockKind.Numbered
import com.thanhdnv.saa.kudos.richtext.KudosBlockKind.Paragraph
import com.thanhdnv.saa.kudos.richtext.KudosBlockKind.Quote
import com.thanhdnv.saa.kudos.richtext.KudosInlineStyle.Bold
import com.thanhdnv.saa.kudos.richtext.KudosInlineStyle.Italic
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** ALG-008 / BR-035: parse never throws, never loses text, and leaves anything unpaired or unsafe literal. */
class KudosMarkdownParserToleranceTest {
    private val id = "11111111-2222-3333-4444-555555555555"

    private fun parse(s: String) = KudosMarkdownCodec.parse(s)

    /** The text of a doc that holds only unstyled text, one line per block; fails when anything was recognised. */
    private fun literalText(doc: KudosRichDoc): String = doc.blocks.joinToString("\n") { block ->
        assertEquals(Paragraph, block.kind)
        block.spans.joinToString("") { span ->
            assertTrue("not literal: $span", span is KudosRichSpan.Text && span.styles.isEmpty())
            (span as KudosRichSpan.Text).text
        }
    }

    private fun assertLiteral(input: String) = assertEquals(input, literalText(parse(input)))

    private val seedContent = "Cảm ơn người em bình thường nhưng phi thường :D Cảm ơn sự chăm chỉ, cần mẫn của em đã tạo động lực " +
        "rất nhiều cho team, để luôn nhắc mình luôn phải nỗ lực hơn nữa trong công việc. <3 và cuộc sống"

    @Test
    fun `old plain text comes back unchanged`() {
        val samples = listOf(
            "Thanks a lot", seedContent, "<3 :D (ok) 100% #tag_one", "a\nb\n\nc", "emoji 🎉 and Đức", "hi @sunner, see you",
            "just 1. one thing", "price > 5 and 3 > 2", "a-b_c=d+e", "line with trailing space ",
        )
        for (s in samples) {
            assertEquals(s, literalText(parse(s)))
            assertEquals(s, KudosMarkdownCodec.serialize(parse(s)))
        }
    }

    @Test
    fun `text with marker characters keeps every character`() {
        val samples = listOf(
            "**", "*a", "a*", "~~x", "x~~", "a**b", "**a *b", "a ~~b", "5 * 3 * 2", "2 * 3 * 4 = 24", "**a **", "** a**",
            "~~ a~~", "a * b", "*", "***", "****", "~", "~~~~", "C:\\temp\\new", "a\\", "\\", "tail \\",
        )
        samples.forEach(::assertLiteral)
    }

    @Test
    fun `unpaired italic does not swallow a later star`() {
        assertLiteral("5 * 3 * 2")
        assertEquals("1 * 2 * 3", literalText(parse("1 * 2 * 3")))
    }

    @Test
    fun `an opening star with no closer leaves a later pair intact`() {
        val spans = parse("2 ** 3 and *x*").blocks.single().spans
        assertEquals(listOf(KudosRichSpan.Text("2 ** 3 and ", emptySet()), KudosRichSpan.Text("x", setOf(Italic))), spans)
    }

    @Test
    fun `unsafe or malformed links stay as the typed text`() {
        val samples = listOf(
            "[x](javascript:alert(1))", "[x](intent://scan/#Intent;scheme=zxing;end)", "[x](tel:1)", "[x](example.com)",
            "[x](ftp://example.com)", "[x](https://)", "[x]()", "[](https://example.com)", "[x](https://a b)",
            "[x](https://example.com", "[x]", "[x", "x]", "[a [b](", "(https://example.com)", "[[x]]", "[x] (https://a.io)",
        )
        samples.forEach(::assertLiteral)
    }

    @Test
    fun `bad mentions stay as the typed text`() {
        listOf("@[x](not-a-uuid)", "@[x]($id", "@[x]", "@[", "@[](${id})", "@", "@[x](${id.dropLast(1)})").forEach(::assertLiteral)
    }

    @Test
    fun `valid constructs are recognised`() {
        val link = KudosRichSpan.Link("go", "https://example.com/x", setOf(Bold))
        assertEquals(listOf(link), parse("**[go](https://example.com/x)**").blocks.single().spans)
        assertEquals(
            listOf(KudosRichSpan.Mention("Đức", id.uppercase())),
            parse("@[Đức](${id.uppercase()})").blocks.single().spans,
        )
        assertEquals(
            listOf(
                KudosRichBlock(Quote, listOf(KudosRichSpan.Text("a", emptySet()))),
                KudosRichBlock(Numbered, emptyList(), 3),
                KudosRichBlock(Paragraph, listOf(KudosRichSpan.Text("b", emptySet()))),
            ),
            parse("> a\n3. \nb").blocks,
        )
        assertEquals(" x", (parse("1.  x").blocks.single().spans.single() as KudosRichSpan.Text).text)
    }

    @Test
    fun `a list start is read from the first item only and too large numbers stay text`() {
        val blocks = parse("5. a\n9. b").blocks
        assertEquals(listOf(5, 1), blocks.map { it.orderedStart })
        assertEquals(listOf(Numbered, Numbered), blocks.map { it.kind })
        assertEquals(2024, parse("2024. foo").blocks.single().orderedStart)
        assertEquals(999_999_999, parse("999999999. a").blocks.single().orderedStart)
        listOf("1000000000. x", "0. x", "007. x", "99999999999999999999. x").forEach(::assertLiteral)
    }

    @Test
    fun `a backslash escapes only syntax characters`() {
        assertEquals("*not italic* [x](y) \\n", literalText(parse("\\*not italic\\* \\[x\\](y) \\n")))
        assertEquals("> text", literalText(parse("\\> text")))
        assertEquals("1. text", literalText(parse("1\\. text")))
    }

    @Test
    fun `a line break inside a styled run does not pair markers across lines`() {
        assertEquals("**a\nb**", literalText(parse("**a\nb**")))
    }

    @Test
    fun `parse of an empty or blank string is an empty doc`() {
        assertEquals(KudosRichDoc(emptyList()), parse(""))
        assertEquals(KudosRichDoc(emptyList()), parse("\n\n"))
    }

    @Test
    fun `random marker soup never throws and never loses a letter`() {
        val random = Random(42)
        val alphabet = "**~~[]()@\\> .1a\n".toList()
        repeat(1_000) {
            val input = String(CharArray(random.nextInt(0, 41)) { alphabet.random(random) })
            assertNoLoss(input)
        }
    }

    @Test
    fun `random soup of valid pieces never throws and never loses a letter`() {
        val random = Random(7)
        val pieces = listOf(
            "**", "*", "~~", "[", "](https://x.io)", "](", "@[", "]($id)", "a", "a", " ", "\\", "\n", "> ", "1. ", ")", "]",
        )
        repeat(1_000) {
            assertNoLoss(buildString { repeat(random.nextInt(0, 16)) { append(pieces.random(random)) } })
        }
    }

    @Test(timeout = 10_000)
    fun `long adversarial lines parse in reasonable time`() {
        val random = Random(1)
        listOf("*a ", "**~~*", "[a](", "@[a", "***a***", "~~*a* ").forEach { piece ->
            parse(piece.repeat(4_000 / piece.length))
            val mixed = buildString { repeat(1_500) { append(listOf("*", "**", "~~", "a", " ", "[", "](").random(random)) } }
            parse(mixed)
        }
    }

    /** The input uses no letter that could hide inside a URL or an id, so every 'a' must show up as visible text. */
    private fun assertNoLoss(input: String) {
        val doc = parse(input)
        assertEquals("letters of: $input", input.count { it == 'a' }, visibleText(doc).count { it == 'a' })
        assertEquals("stable: $input", doc, parse(KudosMarkdownCodec.serialize(doc)))
    }

    private fun visibleText(doc: KudosRichDoc) = doc.blocks.joinToString("\n") { block ->
        block.spans.joinToString("") { span ->
            when (span) {
                is KudosRichSpan.Text -> span.text
                is KudosRichSpan.Link -> span.text
                is KudosRichSpan.Mention -> span.fullName
            }
        }
    }
}
