package com.thanhdnv.saa.kudos.write

import java.text.Normalizer
import java.util.Locale

private val COMBINING_MARKS = Regex("\\p{Mn}+")

/**
 * ALG-006: keeps the recipients whose name contains [query], ignoring case, diacritics and the stroke of "đ"/"Đ"
 * (it has no decomposition, so it folds to "d" by hand: "duc" finds "Đức"). Order is kept; a blank query keeps all.
 */
fun filterRecipients(all: List<RecipientOption>, query: String): List<RecipientOption> {
    val needle = fold(query)
    return if (needle.isEmpty()) all else all.filter { fold(it.fullName).contains(needle) }
}

private fun fold(text: String): String =
    Normalizer.normalize(text.trim().replace('đ', 'd').replace('Đ', 'D'), Normalizer.Form.NFD)
        .replace(COMBINING_MARKS, "")
        .lowercase(Locale.ROOT)
