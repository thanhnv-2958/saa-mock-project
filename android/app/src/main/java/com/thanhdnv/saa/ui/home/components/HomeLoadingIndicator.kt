package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/** Centered spinner that reserves [height], so the layout around it does not jump when data arrives. */
@Composable
internal fun HomeLoadingIndicator(height: Dp, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.a11y_home_loading)
    Box(modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            modifier = Modifier.size(32.dp).semantics { contentDescription = description },
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 3.dp,
        )
    }
}

/** Small inline "Kéo xuống để tải lại" under a block that has no data after the error popup was closed. */
@Composable
internal fun HomeReloadHint(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.home_reload_hint),
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
