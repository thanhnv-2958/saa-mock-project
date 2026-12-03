package com.thanhdnv.saa.home

import com.thanhdnv.saa.language.AppLanguage
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The event date as shown on Home: the UTC+7 calendar day, whatever the device zone, without a time. */
object EventDateFormatter {
    private val eventZone = ZoneOffset.ofHours(7)

    private val formatters: Map<AppLanguage, DateTimeFormatter> = AppLanguage.entries.associateWith { language ->
        val (pattern, locale) = when (language) {
            AppLanguage.VN -> "dd/MM/yyyy" to Locale.ROOT
            AppLanguage.EN -> "MMM d, yyyy" to Locale.ENGLISH
            AppLanguage.JA -> "yyyy年M月d日" to Locale.ROOT
        }
        DateTimeFormatter.ofPattern(pattern, locale).withZone(eventZone)
    }

    fun format(start: Instant, language: AppLanguage): String = formatters.getValue(language).format(start)
}
