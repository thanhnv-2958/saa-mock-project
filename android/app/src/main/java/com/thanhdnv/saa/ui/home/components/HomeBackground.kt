package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.thanhdnv.saa.R

private const val DESIGN_WIDTH = 375f
private const val DESIGN_BG_HEIGHT = 812f      // "mm_media_bg" group (node 6885:8979)
private const val KEYVISUAL_HEIGHT = 722.719f  // "MM_MEDIA_Keyvisual BG"

/**
 * Key-visual artwork with its two shadows ("mm_media_bg", 375x812 at the top of the content and scrolling with it):
 * left-to-right dark fade (Shadow Left) and a bottom fade that is solid from y 699 and clear at y 368 (Shadow Bottom).
 * The artwork is pre-cropped to the visible 375x723 area (mirrored, as in the design).
 */
@Composable
internal fun HomeBackground(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val base = colors.background
    val shadowLeftMid = colors.surfaceContainerLow
    Box(modifier.fillMaxWidth().aspectRatio(DESIGN_WIDTH / DESIGN_BG_HEIGHT)) {
        Image(
            painter = painterResource(R.drawable.home_bg_keyvisual),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .aspectRatio(DESIGN_WIDTH / KEYVISUAL_HEIGHT),
            contentScale = ContentScale.FillBounds,
        )
        Box(
            Modifier.matchParentSize().drawBehind {
                drawRect(
                    Brush.horizontalGradient(
                        0f to base,
                        0.240385f to shadowLeftMid,
                        1f to base.copy(alpha = 0f),
                        startX = 0f,
                        endX = size.width * (289.703f / DESIGN_WIDTH),
                    ),
                )
            },
        )
        Box(
            Modifier.matchParentSize().drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        0f to base.copy(alpha = 0f),
                        (368f / DESIGN_BG_HEIGHT) to base.copy(alpha = 0f),
                        (699.2f / DESIGN_BG_HEIGHT) to base,
                        1f to base,
                    ),
                )
            },
        )
    }
}
