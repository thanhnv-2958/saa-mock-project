package com.thanhdnv.saa.kudos.richtext

import com.thanhdnv.saa.kudos.richtext.KudosBlockKind.Numbered
import com.thanhdnv.saa.kudos.richtext.KudosBlockKind.Paragraph
import com.thanhdnv.saa.kudos.richtext.KudosBlockKind.Quote
import com.thanhdnv.saa.kudos.richtext.KudosInlineStyle.Bold
import com.thanhdnv.saa.kudos.richtext.KudosInlineStyle.Italic
import com.thanhdnv.saa.kudos.richtext.KudosInlineStyle.Strike
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** SC-015 / ALG-007: `parse(serialize(doc)) == doc` for normalised docs, with the stored text pinned per fixture. */
class KudosMarkdownRoundTripTest {
    private class Fixture(val name: String, val doc: KudosRichDoc, val markdown: String)

    private val id1 = "11111111-2222-3333-4444-555555555555"
    private val id2 = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"
    private val url = "https://example.com/a?b=1"

    private fun t(text: String, vararg styles: KudosInlineStyle) = KudosRichSpan.Text(text, styles.toSet())
    private fun link(text: String, address: String = url, vararg styles: KudosInlineStyle) =
        KudosRichSpan.Link(text, address, styles.toSet())
    private fun mention(name: String, id: String = id1) = KudosRichSpan.Mention(name, id)
    private fun p(vararg spans: KudosRichSpan) = KudosRichBlock(Paragraph, spans.toList())
    private fun n(vararg spans: KudosRichSpan) = KudosRichBlock(Numbered, spans.toList())
    private fun nStart(start: Int, vararg spans: KudosRichSpan) = KudosRichBlock(Numbered, spans.toList(), start)
    private fun q(vararg spans: KudosRichSpan) = KudosRichBlock(Quote, spans.toList())
    private fun doc(vararg blocks: KudosRichBlock) = KudosRichDoc(blocks.toList())
    private fun fixture(name: String, markdown: String, vararg blocks: KudosRichBlock) =
        Fixture(name, doc(*blocks), markdown)

    private val fixtures = listOf(
        fixture("bold", "**hi**", p(t("hi", Bold))),
        fixture("italic", "*hi*", p(t("hi", Italic))),
        fixture("strike", "~~hi~~", p(t("hi", Strike))),
        fixture("bold and italic nested", "***hi***", p(t("hi", Bold, Italic))),
        fixture("all three styles", "***~~hi~~***", p(t("hi", Bold, Italic, Strike))),
        fixture("styles side by side", "a **b** *c*", p(t("a "), t("b", Bold), t(" "), t("c", Italic))),
        fixture(
            "adjacent spans with overlapping styles", "**a*****b****c*",
            p(t("a", Bold), t("b", Bold, Italic), t("c", Italic)),
        ),
        fixture(
            "styles ending in one star run", "***a****b*",
            p(t("a", Bold, Italic), t("b", Italic)),
        ),
        fixture("strike inside link text", "~~[see](https://example.com/a?b=1)~~", p(link("see", url, Strike))),
        fixture("link", "[site](https://example.com/a?b=1)", p(link("site"))),
        fixture(
            "link with a closing parenthesis in the url", "[w](https://en.wikipedia.org/wiki/Foo_(bar\\))",
            p(link("w", "https://en.wikipedia.org/wiki/Foo_(bar)")),
        ),
        fixture("brackets in link text", "[\\[x\\]](https://example.com/a?b=1)", p(link("[x]"))),
        fixture("numbered list of three", "1. a\n2. b\n3. c", n(t("a")), n(t("b")), n(t("c"))),
        fixture("two lists restart from one", "1. a\nmid\n1. b", n(t("a")), p(t("mid")), n(t("b"))),
        fixture("list keeps its typed start", "5. a\n6. b", nStart(5, t("a")), n(t("b"))),
        fixture("a year before a dot is a start", "2024. foo", nStart(2024, t("foo"))),
        fixture(
            "two lists keep their own starts", "3. a\n4. b\nmid\n7. c",
            nStart(3, t("a")), n(t("b")), p(t("mid")), nStart(7, t("c")),
        ),
        fixture("largest start", "999999999. a", nStart(999_999_999, t("a"))),
        fixture("number too large for a start is text", "1234567890. x", p(t("1234567890. x"))),
        fixture("quote", "> wise words", q(t("wise words"))),
        fixture("quote then list are separate blocks", "> q\n1. a", q(t("q")), n(t("a"))),
        fixture("formatted list item", "1. **x** y", n(t("x", Bold), t(" y"))),
        fixture("mention alone", "@[Nguyễn Văn Đức]($id1)", p(mention("Nguyễn Văn Đức"))),
        fixture(
            "mention in a bold paragraph", "**Cảm ơn** @[Đức]($id1)!",
            p(t("Cảm ơn", Bold), t(" "), mention("Đức"), t("!")),
        ),
        fixture("two mentions", "@[A]($id1) @[B]($id2)", p(mention("A"), t(" "), mention("B", id2))),
        fixture("typed bold markers", "\\*\\*x\\*\\*", p(t("**x**"))),
        fixture("typed link syntax", "\\[a\\](b)", p(t("[a](b)"))),
        fixture("typed mention syntax", "\\@\\[x\\](y)", p(t("@[x](y)"))),
        fixture("typed single markers", "5 \\* 3 \\~ 2", p(t("5 * 3 ~ 2"))),
        fixture("typed backslash", "a\\\\b", p(t("a\\b"))),
        fixture("plain paragraph starting with quote prefix", "\\> not a quote", p(t("> not a quote"))),
        fixture("plain paragraph starting with list prefix", "1\\. not a list", p(t("1. not a list"))),
        fixture("quote whose text starts with quote prefix", "> > x", q(t("> x"))),
        fixture("list item whose text starts with list prefix", "1. 1. x", n(t("1. x"))),
        fixture("empty paragraph between", "a\n\nb", p(t("a")), p(), p(t("b"))),
        fixture("empty doc", ""),
        fixture(
            "Vietnamese diacritics", "Cảm ơn **Nguyễn Thị Ánh** đã giúp đỡ",
            p(t("Cảm ơn "), t("Nguyễn Thị Ánh", Bold), t(" đã giúp đỡ")),
        ),
        fixture(
            "emoji and surrogate pairs", "*Great 🎉 job 👨‍👩‍👧*\n> 🙏",
            p(t("Great 🎉 job 👨‍👩‍👧", Italic)), q(t("🙏")),
        ),
    )

    @Test
    fun `there are at least 20 fixtures`() {
        assertTrue("fixtures: ${fixtures.size}", fixtures.size >= 20)
    }

    @Test
    fun `every fixture serializes to the pinned text and parses back to itself`() {
        for (f in fixtures) {
            assertEquals("serialize ${f.name}", f.markdown, KudosMarkdownCodec.serialize(f.doc))
            assertEquals("parse ${f.name}", f.doc, KudosMarkdownCodec.parse(f.markdown))
        }
    }

    @Test
    fun `serialized text survives the sender trim`() {
        for (f in fixtures) {
            assertEquals("trim ${f.name}", f.doc, KudosMarkdownCodec.parse(KudosMarkdownCodec.serialize(f.doc).trim()))
        }
    }

    @Test
    fun `numbered items count up from the first typed number`() {
        val parsed = KudosMarkdownCodec.parse("5. a\n9. b\n\n9. c")
        assertEquals("5. a\n6. b\n\n9. c", KudosMarkdownCodec.serialize(parsed))
    }

    @Test
    fun `old text with a leading number comes back byte identical`() {
        for (s in listOf("5. a", "2024. năm", "3. a\n4. b\n5. c", "10. x\nplain\n2. y")) {
            assertEquals(s, KudosMarkdownCodec.serialize(KudosMarkdownCodec.parse(s)))
        }
    }

    @Test
    fun `a start outside the allowed range is clamped`() {
        assertEquals("1. a", KudosMarkdownCodec.serialize(doc(nStart(-4, t("a")))))
        assertEquals("1. a", KudosMarkdownCodec.serialize(doc(nStart(0, t("a")))))
        assertEquals("999999999. a", KudosMarkdownCodec.serialize(doc(nStart(Int.MAX_VALUE, t("a")))))
        assertEquals("5. a\n6. b", KudosMarkdownCodec.serialize(doc(nStart(5, t("a")), nStart(9, t("b")))))
        assertEquals("a", KudosMarkdownCodec.serialize(doc(KudosRichBlock(Paragraph, listOf(t("a")), 9))))
    }

    @Test
    fun `trailing empty blocks are dropped`() {
        val doc = doc(p(t("a")), p(), n(), q())
        assertEquals("a", KudosMarkdownCodec.serialize(doc))
        assertEquals(doc(p(t("a"))), KudosMarkdownCodec.parse("a\n\n\n"))
    }

    @Test
    fun `whitespace at the edge of styled text moves outside the markers`() {
        val serialized = KudosMarkdownCodec.serialize(doc(p(t(" a ", Bold), t("b"))))
        assertEquals(" **a** b", serialized)
        assertEquals(doc(p(t(" "), t("a", Bold), t(" b"))), KudosMarkdownCodec.parse(serialized))
        assertEquals("a **b**", KudosMarkdownCodec.serialize(doc(p(t("a"), t(" ", Italic), t("b", Bold)))))
    }

    @Test
    fun `a link or mention the parser would refuse is written as plain text`() {
        val bad = doc(p(link("x", "javascript:alert(1)"), t(" "), mention("Đức", "not-a-uuid"), link("", url)))
        assertEquals("x @Đức", KudosMarkdownCodec.serialize(bad))
    }

    @Test
    fun `a link address is trimmed`() {
        assertEquals("[x](https://a.io)", KudosMarkdownCodec.serialize(doc(p(link("x", "  https://a.io ")))))
    }

    @Test
    fun `random documents survive the round trip`() {
        val random = Random(20261216)
        repeat(1_500) { round ->
            val original = randomDoc(random)
            val serialized = KudosMarkdownCodec.serialize(original)
            assertEquals("round $round: $serialized", canonical(original), KudosMarkdownCodec.parse(serialized))
            assertEquals(serialized, KudosMarkdownCodec.serialize(KudosMarkdownCodec.parse(serialized)))
        }
    }

    private fun canonical(doc: KudosRichDoc) = KudosRichDoc(
        normalizeBlocks(doc.blocks).dropLastWhile { it.spans.isEmpty() },
    )

    private fun randomDoc(random: Random): KudosRichDoc =
        KudosRichDoc(
            List(random.nextInt(0, 5)) {
                KudosRichBlock(KudosBlockKind.entries.random(random), randomSpans(random), listOf(-3, 0, 1, 5, 42, 999_999_999, Int.MAX_VALUE).random(random))
            },
        )

    private fun randomSpans(random: Random): List<KudosRichSpan> = List(random.nextInt(0, 6)) {
        val styles = KudosInlineStyle.entries.filter { random.nextBoolean() }.toSet()
        when (random.nextInt(8)) {
            0 -> KudosRichSpan.Link(randomText(random, 6), "https://e.io/" + randomText(random, 4), styles)
            1 -> KudosRichSpan.Mention(randomText(random, 6), if (random.nextBoolean()) id1 else id2)
            else -> KudosRichSpan.Text(randomText(random, 10), styles)
        }
    }

    private fun randomText(random: Random, max: Int): String {
        val alphabet = listOf("a", "b", " ", " ", "*", "~", "[", "]", "(", ")", "\\", "@", ">", ".", "1", "Đ", "🎉", "**", "~~", "](", "@[")
        return buildString { repeat(random.nextInt(0, max)) { append(alphabet.random(random)) } }
    }
}
