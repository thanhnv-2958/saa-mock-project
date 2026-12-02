package com.thanhdnv.saa.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.thanhdnv.saa.R

/**
 * Key-visual artwork (node 6885:8965, pre-cropped to the visible 375x812 area) with the left-to-right
 * dark fade (node "linear") that keeps the text readable.
 */
@Composable
internal fun LoginBackground(modifier: Modifier = Modifier) {
    val fade = MaterialTheme.colorScheme.background
    Box(modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.login_bg_keyvisual),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        Brush.horizontalGradient(
                            0f to fade,
                            0.309423f to fade.copy(alpha = 0.9f),
                            0.585609f to fade.copy(alpha = 0.6f),
                            1f to Color.Transparent,
                            startX = 0f,
                            endX = size.width * (351.046f / 375f),
                        ),
                    )
                },
        )
    }
}
