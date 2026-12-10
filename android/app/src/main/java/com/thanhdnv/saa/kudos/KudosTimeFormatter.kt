package com.thanhdnv.saa.kudos

import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Kudos timestamps (F005 BR-004, D015) in the caller's zone (the device zone in the UI). Both formats are fixed
 * ASCII text: they do not follow the app language or the JVM default locale.
 */
object KudosTimeFormatter {
    private val cardFormat = DateTimeFormatter.ofPattern("HH:mm - MM/dd/yyyy", Locale.US)
    private val spotlightFormat = DateTimeFormatter.ofPattern("hh:mma", Locale.US)

    /** Card time "HH:mm - MM/DD/YYYY", e.g. "10:00 - 10/30/2025". */
    fun card(at: OffsetDateTime, zone: ZoneId): String = at.atZoneSameInstant(zone).format(cardFormat)

    /** Spotlight "latest Kudos" time "hh:mma", e.g. "08:30PM" (Figma literal, AM/PM in English everywhere). */
    fun spotlight(at: OffsetDateTime, zone: ZoneId): String = at.atZoneSameInstant(zone).format(spotlightFormat)
}
