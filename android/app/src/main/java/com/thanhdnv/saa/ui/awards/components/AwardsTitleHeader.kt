package com.thanhdnv.saa.ui.awards.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.home.components.fullLineBox

/**
 * "mms_B.1_header" (node 6885:10758, 335x81): eyebrow 12/16, 1 divider, 22/28 gold title, 4 apart. Same as Home's section
 * header except the title box is 247 wide (not 335), which is what breaks it into "Hệ thống giải thưởng" / "SAA 2025";
 * HomeSectionHeader cannot narrow only the title, so this is its own composable.
 */
@Composable
internal fun AwardsTitleHeader(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.home_awards_eyebrow),
            style = MaterialTheme.typography.bodySmall.fullLineBox(),
            color = colors.onBackground,
        )
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
        Text(
            text = stringResource(R.string.awards_title),
            modifier = Modifier.widthIn(max = 247.dp).semantics { heading() },
            style = MaterialTheme.typography.titleLarge.fullLineBox(),
            color = colors.primary,
        )
    }
}
