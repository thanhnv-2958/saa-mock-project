package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.thanhdnv.saa.ui.home.components.fullLineBox

/**
 * Montserrat text style at a design-specific size: the Kudos frame uses sizes (10 / 6 / 4 ...) that no M3 role has, so the family
 * comes from the theme (`bodySmall`) and size, weight, line box and tracking are the Figma values. Full line box as on Home.
 */
@Composable
internal fun kudosText(
    size: TextUnit,
    lineHeight: TextUnit,
    weight: FontWeight = FontWeight.Normal,
    letterSpacing: TextUnit = 0.sp,
): TextStyle = MaterialTheme.typography.bodySmall
    .copy(fontSize = size, lineHeight = lineHeight, fontWeight = weight, letterSpacing = letterSpacing)
    .fullLineBox()
