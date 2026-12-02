package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/** Blank-state value of a countdown unit: two "-" tiles. */
internal const val COUNTDOWN_BLANK = "--"

/** DAYS / HOURS / MINUTES tiles (node 6885:8988): 16 between units, 8 between digit tiles, 4 above the label. */
@Composable
internal fun CountdownRow(days: String, hours: String, minutes: String, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        CountdownUnit(days, stringResource(R.string.home_countdown_days))
        CountdownUnit(hours, stringResource(R.string.home_countdown_hours))
        CountdownUnit(minutes, stringResource(R.string.home_countdown_minutes))
    }
}

@Composable
private fun CountdownUnit(value: String, label: String, modifier: Modifier = Modifier) {
    val spoken = if (value == COUNTDOWN_BLANK) label else "$value $label"
    Column(
        modifier.semantics(mergeDescendants = true) { contentDescription = spoken },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            value.forEach { CountdownDigitTile(it) }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.fullLineBox(),
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}
