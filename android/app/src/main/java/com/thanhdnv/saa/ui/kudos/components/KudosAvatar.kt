package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Round placeholder with the initials (no image library; the design shows a photo). Disc [size], #EEE fill, white [border]
 * ("mms_B.3.1_Avatar người gửi" 24 / 0.865, "userAvatar" 32 / 1.483). Decorative: the name is always read next to it.
 */
@Composable
internal fun KudosAvatar(
    initials: String,
    size: Dp,
    border: Dp,
    textSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.surfaceBright)
            .border(border, colors.onBackground, CircleShape)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = kudosText(textSize, textSize * 1.2f, FontWeight.Bold),
            color = colors.onPrimary,
            maxLines = 1,
        )
    }
}

internal val CardAvatarSize = 24.dp
internal val CardAvatarTextSize = 9.sp
