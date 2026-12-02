package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.login.LanguageSelector

/**
 * Signed-in header (node 6885:9057, 375x104): dark fade at 0.9 opacity, Sun* Annual Awards logo (left), then language
 * selector, search and bell (right, 10 apart). The design's iOS status bar (44) is the Android system bar, so the header
 * spans status-bar inset + 60. [hasUnread] shows the red badge dot on the bell (hidden by default: no notification system yet).
 */
@Composable
fun ShellHeader(
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit,
    hasUnread: Boolean = false,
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
            painter = painterResource(R.drawable.home_logo_saa),
            contentDescription = stringResource(R.string.a11y_app_logo),
            modifier = Modifier
                .padding(start = 20.dp, top = statusBar + 8.dp)
                .size(width = 48.dp, height = 44.dp),
            contentScale = ContentScale.FillBounds,
        )
        // Search / bell icons are 24 with 32 tap targets, hence 6 + 2 between the controls and 16 (= 20 - 4) at the end.
        Row(
            modifier = Modifier.align(Alignment.TopEnd).padding(top = statusBar + 20.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LanguageSelector(selected = language, onSelected = onLanguageSelected)
            Spacer(Modifier.width(6.dp))
            HeaderIconButton(R.drawable.ic_search, stringResource(R.string.a11y_home_search), onSearchClick)
            Spacer(Modifier.width(2.dp))
            HeaderIconButton(R.drawable.ic_notification, stringResource(R.string.a11y_home_notifications), onBellClick, showBadge = hasUnread)
        }
    }
}

@Composable
private fun HeaderIconButton(iconRes: Int, description: String, onClick: () -> Unit, showBadge: Boolean = false) {
    Box(
        Modifier.size(32.dp).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(iconRes), contentDescription = description, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onBackground)
        if (showBadge) {
            // Badge dot (node mm_media_Badge/Dot): 8 circle at (15, 1) inside the 24 icon.
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 19.dp, y = 5.dp)
                    .size(8.dp)
                    .background(MaterialTheme.colorScheme.tertiary, CircleShape),
            )
        }
    }
}
