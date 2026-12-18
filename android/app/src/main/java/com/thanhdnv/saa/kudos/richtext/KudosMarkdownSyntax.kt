package com.thanhdnv.saa.kudos.richtext

/** The one marker table the serializer and the parser both read, so the two directions cannot drift apart. */
internal enum class KudosMarker(val token: String, val style: KudosInlineStyle) {
    Bold("**", KudosInlineStyle.Bold),
    Italic("*", KudosInlineStyle.Italic),
    Strike("~~", KudosInlineStyle.Strike),
}

internal object KudosMarkdownSyntax {
    const val ESCAPE = '\\'

    /** Characters a backslash may escape; any other backslash stays literal so old text like `C:\temp` is kept. */
    const val ESCAPABLE = "\\*~[]@>.)"

    /** Nesting order when a span carries several styles, outermost first: `***~~text~~***`. */
    val NESTING = listOf(KudosMarker.Bold, KudosMarker.Italic, KudosMarker.Strike)

    /** Order in which the parser tries to open a marker at one position: the longer `**` before `*`. */
    val OPEN_ORDER = listOf(KudosMarker.Bold, KudosMarker.Strike, KudosMarker.Italic)

    const val QUOTE_PREFIX = "> "

    /** "N. " at the start of a line, N in 1..[KUDOS_MAX_ORDERED_START] without leading zeros; group 1 is N. */
    val NUMBER_PREFIX = Regex("^([1-9]\\d{0,8})\\. ")

    private val UUID = Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")

    fun isUuid(id: String): Boolean = id.length == 36 && UUID.matches(id)

    /** One predicate for "space" in flanking checks and edge trimming; also what `String.trim()` removes. */
    fun isBlank(c: Char): Boolean = c.isWhitespace()
}
