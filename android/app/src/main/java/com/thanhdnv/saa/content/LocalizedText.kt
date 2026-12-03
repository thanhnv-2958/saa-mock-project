package com.thanhdnv.saa.content

import com.thanhdnv.saa.language.AppLanguage

/** One text field stored in all three display languages. [vn] is the fallback language and is never blank. */
data class LocalizedText(val vn: String, val en: String?, val ja: String?) {
    /** The text in [language]; a null or blank value falls back to [vn]. Applies per field, never to a whole record. */
    fun pick(language: AppLanguage): String {
        val chosen = when (language) {
            AppLanguage.VN -> vn
            AppLanguage.EN -> en
            AppLanguage.JA -> ja
        }
        return if (chosen.isNullOrBlank()) vn else chosen
    }
}

/**
 * Builds a [LocalizedText] from the three columns of a row that crossed in from the server.
 * A missing or blank [vn] means the row is unusable: throws, which [loadCatching] turns into a failed load.
 */
internal fun localizedTextOf(column: String, vn: String?, en: String?, ja: String?): LocalizedText {
    require(!vn.isNullOrBlank()) { "${column}_vn is blank" }
    return LocalizedText(vn, en, ja)
}
