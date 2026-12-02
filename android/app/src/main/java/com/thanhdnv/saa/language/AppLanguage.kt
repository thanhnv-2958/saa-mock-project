package com.thanhdnv.saa.language

import java.util.Locale

/** Display languages offered by the language selector. [code] is the label shown/persisted, [localeTag] a BCP-47 language tag. */
enum class AppLanguage(val code: String, val localeTag: String) {
    VN("VN", "vi"),
    EN("EN", "en"),
    JA("JA", "ja");

    companion object {
        /** Maps a locale tag (e.g. "ja", "en-GB") to a language; unknown or null falls back to [VN]. */
        fun fromLocaleTag(tag: String?): AppLanguage {
            val language = tag?.trim()?.split('-', '_')?.firstOrNull()?.lowercase(Locale.ROOT)
            return entries.firstOrNull { it.localeTag == language } ?: VN
        }
    }
}
