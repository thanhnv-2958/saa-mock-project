package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Eyebrow (12/16) over a 1 divider over the 22/28 gold title, 4 apart (nodes 6885:9031, 6885:9040; 335x53). */
@Composable
internal fun HomeSectionHeader(eyebrow: String, title: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(eyebrow, style = MaterialTheme.typography.bodySmall.fullLineBox(), color = colors.onBackground)
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge.fullLineBox(),
            color = colors.primary,
        )
    }
}
