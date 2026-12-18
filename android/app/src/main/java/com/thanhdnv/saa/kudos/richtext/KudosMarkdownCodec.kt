package com.thanhdnv.saa.kudos.richtext

/**
 * Storage format of formatted Kudos content (FR-017): a small Markdown subset, no library involved so the editor
 * library can change without touching what is stored. [serialize] is ALG-007, [parse] is ALG-008.
 */
object KudosMarkdownCodec {
    /** Never throws and never loses text: whatever is not a valid, paired marker stays literal text (BR-035). */
    fun parse(markdown: String): KudosRichDoc = KudosMarkdownParser.parse(markdown)

    /** For every normalised doc `parse(serialize(doc)) == doc`; invalid links and mentions degrade to plain text. */
    fun serialize(doc: KudosRichDoc): String = KudosMarkdownSerializer.serialize(doc)
}
