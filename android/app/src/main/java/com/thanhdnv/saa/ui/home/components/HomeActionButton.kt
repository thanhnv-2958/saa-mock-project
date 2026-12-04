package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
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
    val size = if (style == HomeButtonStyle.Plain) Modifier.heightIn(min = 32.dp) else Modifier.heightIn(min = 40.dp)
    // Horizontal padding only: the design lists 12 / 10 / 10 all round, but the box is at least 40 / 32 high (it grows with a
    // large font scale) and the 20 high label and 24 arrow are centred in it, so vertical padding would squeeze them.
    // The design's own content (label 113 + 8 + arrow 24 + padding 2 x 12 = 169) is wider than the 160 box, so the padding is
    // soft: the content may eat into it down to SOFT_PADDING_FLOOR before the label ellipsizes.
    val padding = when (style) {
        HomeButtonStyle.Filled -> Modifier.softHorizontalPadding(12.dp)
        HomeButtonStyle.Outlined -> Modifier.softHorizontalPadding(10.dp)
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
            // weight(fill = false): the label keeps its natural width while it fits, and at a large font scale it ellipsizes
            // instead of pushing the arrow out.
            modifier = Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.labelLarge.fullLineBox(),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(painterResource(R.drawable.ic_arrow_outward), contentDescription = null, modifier = Modifier.size(24.dp), tint = contentColor)
    }
}

private val SOFT_PADDING_FLOOR = 4.dp

/**
 * Horizontal padding of [padding] that gives way only to keep the label whole: when the content fits in the box with
 * [SOFT_PADDING_FLOOR] on each side (the design's own 160 box holds 169 of content), it is measured at its natural width and
 * centred, overflowing the nominal padding but never the box. When it would not fit even then (a large font scale), the nominal
 * padding is kept and the label ellipsizes.
 */
private fun Modifier.softHorizontalPadding(padding: Dp): Modifier = layout { measurable, constraints ->
    val nominal = padding.roundToPx() * 2
    val floor = minOf(padding, SOFT_PADDING_FLOOR).roundToPx() * 2
    // Intrinsic, not an unbounded measure: a Row hands its weighted label no room when its own width is unbounded.
    val natural = measurable.maxIntrinsicWidth(constraints.maxHeight)
    val padded = if (constraints.hasBoundedWidth && natural > constraints.maxWidth - floor) nominal else floor.coerceAtMost(nominal)
    val maxContent = if (constraints.hasBoundedWidth) (constraints.maxWidth - padded).coerceAtLeast(0) else constraints.maxWidth
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = maxContent))
    val width = constraints.constrainWidth(placeable.width + nominal)
    val height = constraints.constrainHeight(placeable.height)
    layout(width, height) { placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2) }
}
