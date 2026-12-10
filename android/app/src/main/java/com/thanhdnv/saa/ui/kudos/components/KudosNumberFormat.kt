package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.text.NumberFormat

/** Integer with the thousands separator of the app locale (VN "1.000", EN and JA "1,000"); the locale comes from the Configuration. */
@Composable
internal fun rememberKudosNumber(value: Int): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(value, locale) { NumberFormat.getIntegerInstance(locale).format(value) }
}
