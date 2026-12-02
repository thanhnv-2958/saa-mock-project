package com.thanhdnv.saa.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.language.AppLanguage

/**
 * Header (node 6885:8972): dark fade at 0.9 opacity, Sun* Annual Awards logo (left) and language selector (right).
 * The design's iOS status bar (44) is the Android system bar here, so everything is offset by the status-bar inset
 * and the header spans inset + 60 (design: 44 + 60 = 104).
 */
@Composable
internal fun LoginHeader(
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val base = MaterialTheme.colorScheme.background
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        modifier
            .fillMaxWidth()
            .height(statusBar + 60.dp)
            .graphicsLayer { alpha = 0.9f }
            .drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        0f to base,
                        0.764423f to base.copy(alpha = 0.30f),
                        0.846154f to base.copy(alpha = 0.20f),
                        0.887019f to base.copy(alpha = 0.15f),
                        0.927885f to base.copy(alpha = 0.10f),
                        0.963942f to base.copy(alpha = 0.05f),
                        1f to base.copy(alpha = 0f),
                    ),
                )
            },
    ) {
        Image(
            painter = painterResource(R.drawable.login_logo_saa),
            contentDescription = stringResource(R.string.a11y_app_logo),
            modifier = Modifier
                .padding(start = 20.dp, top = statusBar + 8.dp)
                .size(width = 48.dp, height = 44.dp),
            contentScale = ContentScale.FillBounds,
        )
        LanguageSelector(
            selected = language,
            onSelected = onLanguageSelected,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = statusBar + 20.dp, end = 20.dp),
        )
    }
}
