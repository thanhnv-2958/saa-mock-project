package com.thanhdnv.saa.ui.home.components

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle

/**
 * Compose trims the leading above the first line and below the last one when a line height is set, so a one-line
 * "14/20" text is only about 17 high. Figma text boxes keep the full line height, and the Home spacing is built on
 * that (Coming soon 20, info line 24, section title 28, three-line description 60). Keeping the full line box makes
 * the auto-layout gaps of the design add up.
 */
private val FullLineBox = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

internal fun TextStyle.fullLineBox(): TextStyle = copy(lineHeightStyle = FullLineBox)
