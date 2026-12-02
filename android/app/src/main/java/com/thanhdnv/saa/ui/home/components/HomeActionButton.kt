package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

internal enum class HomeButtonStyle { Filled, Outlined, Plain }

/**
 * Label + outward-arrow button of the Home screen (nodes 6885:9026 filled 160x40, 6885:9027 outlined 159x40,
 * award card "Chi tiết" plain 84x32). Radius 4, label Medium 14/20, arrow 24.
 */
@Composable
internal fun HomeActionButton(
    label: String,
    onClick: () -> Unit,
    style: HomeButtonStyle,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(4.dp)
    val contentColor = if (style == HomeButtonStyle.Filled) colors.onPrimary else colors.onBackground
    val surface = when (style) {
        HomeButtonStyle.Filled -> Modifier.background(colors.primary, shape)
        HomeButtonStyle.Outlined -> Modifier
            .background(colors.secondaryContainer, shape)
            .border(BorderStroke(1.dp, colors.outline), shape)
        HomeButtonStyle.Plain -> Modifier
    }
    val size = if (style == HomeButtonStyle.Plain) Modifier.height(32.dp) else Modifier.height(40.dp)
    // Horizontal padding only: the design lists 12 / 10 / 10 all round, but the box is a fixed 40 / 32 high and the 20 high
    // label and 24 arrow are centred in it, so vertical padding would squeeze (and clip) them.
    val padding = when (style) {
        HomeButtonStyle.Filled -> Modifier.padding(horizontal = 12.dp)
        HomeButtonStyle.Outlined -> Modifier.padding(horizontal = 10.dp)
        HomeButtonStyle.Plain -> Modifier
    }
    Row(
        modifier = modifier
            .then(size)
            .clip(shape)
            .then(surface)
            .clickable(role = Role.Button, onClick = onClick)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier)
            .then(padding),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.fullLineBox(),
            color = contentColor,
            maxLines = 1,
        )
        Icon(painterResource(R.drawable.ic_arrow_outward), contentDescription = null, modifier = Modifier.size(24.dp), tint = contentColor)
    }
}
