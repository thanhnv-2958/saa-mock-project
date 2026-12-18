package com.thanhdnv.saa.kudos.richtext

/** Block-level kind of one line of Kudos content (FR-322, BR-032: a block is exactly one of these). */
enum class KudosBlockKind { Paragraph, Numbered, Quote }

enum class KudosInlineStyle { Bold, Italic, Strike }

sealed interface KudosRichSpan {
    data class Text(val text: String, val styles: Set<KudosInlineStyle>) : KudosRichSpan

    data class Link(val text: String, val url: String, val styles: Set<KudosInlineStyle>) : KudosRichSpan

    /** BR-034: one atomic token carrying the Sunner's full name (snapshot at typing time) and id; never styled. */
    data class Mention(val fullName: String, val sunnerId: String) : KudosRichSpan
}

/**
 * [orderedStart] is the number a list starts at (1..[KUDOS_MAX_ORDERED_START]) and is read only on the first Numbered
 * block of a run; later items count up from it, so their value is always 1 in a normalised doc, as is any other kind's.
 */
data class KudosRichBlock(val kind: KudosBlockKind, val spans: List<KudosRichSpan>, val orderedStart: Int = 1)

/** Larger numbers are not a list start and stay literal text. */
const val KUDOS_MAX_ORDERED_START = 999_999_999

data class KudosRichDoc(val blocks: List<KudosRichBlock>)
