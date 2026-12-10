package com.thanhdnv.saa.ui.kudos.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thanhdnv.saa.R

/**
 * "mm_media_danh hiệu" (component set 6885:8331, 45x9, light-gold 0.23 border, pill). Only two variants exist in the design,
 * "Rising Hero" (6885:8332) and "Legend Hero" (6885:8335): artwork (Root Further leaves / gold glow) with two-tone text. The
 * design exports lose the per-word text colours, so each is a raster taken from the frame render (360x72 = 8x, transparent
 * outside the pill) and read by TalkBack as the title. Any other title (no design) falls back to a plain dark pill.
 */
@Composable
internal fun KudosTitleChip(text: String) {
    val artwork = titleChipArtwork(text)
    if (artwork == null) {
        GenericTitleChip(text)
        return
    }
    Image(
        painter = painterResource(artwork),
        contentDescription = text,
        modifier = Modifier.size(width = 45.dp, height = 9.dp),
        contentScale = ContentScale.FillBounds,
    )
}

@DrawableRes
private fun titleChipArtwork(title: String): Int? = when (title.trim()) {
    "Rising Hero" -> R.drawable.kudos_title_chip_rising_hero
    "Legend Hero" -> R.drawable.kudos_title_chip_legend_hero
    else -> null
}

/** Dark teal fill (50% #092432 in the design), 6 Bold white text with a thin shadow; for titles the design has no artwork for. */
@Composable
private fun GenericTitleChip(text: String) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    Text(
        text = text,
        modifier = Modifier
            .widthIn(min = 45.dp, max = 58.dp)
            .heightIn(min = 9.dp)
            .clip(shape)
            .background(colors.tertiaryContainer)
            .border(0.231.dp, colors.primary, shape)
            .padding(horizontal = 3.dp),
        style = kudosText(6.sp, 9.sp, FontWeight.Bold, 0.038.sp).copy(shadow = Shadow(Color.Black, blurRadius = 1f)),
        color = colors.onBackground,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
