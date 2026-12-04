package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Opacity of the status-bar veil, shared with the pinned header's backdrop so the two read as one band. */
internal const val SCRIM_ALPHA = 0.7f

/**
 * Dark veil exactly the height of the status bar, in the app background colour, drawn over the scrolling content so the
 * clock and battery stay legible. At the top of the page the content under the bar is already that colour (header fade,
 * background art), so it is practically invisible there. It takes no touches and has no semantics.
 */
@Composable
fun StatusBarScrim(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .background(MaterialTheme.colorScheme.background.copy(alpha = SCRIM_ALPHA)),
    )
}
