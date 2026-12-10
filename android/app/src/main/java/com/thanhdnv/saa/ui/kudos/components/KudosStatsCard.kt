package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.home.components.fullLineBox

/**
 * "mms_D.1_Thống kê tổng quat" (node 6885:9223, 336x246): #00070C fill, 0.79 border #998C5F, 8 radius, 12 padding, rows 12 apart
 * (20 / 20 / 29 / 1 rule / 20 / 20), then the "Mở quà" button. The button is 40 in the design and has a 48 touch box here, so the
 * 12 gap above it and the 12 padding below become 8 + 8 around the 48 box: the card keeps its height.
 */
@Composable
internal fun KudosStatsCard(stats: KudosStatsUi, onOpenGift: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainerLowest)
            .border(0.794.dp, colors.outline, shape)
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StatRow(stringResource(R.string.kudos_stat_received), stats.kudosReceived)
            StatRow(stringResource(R.string.kudos_stat_sent), stats.kudosSent)
            StatRow(stringResource(R.string.kudos_stat_hearts), stats.heartsReceived, showDoubleBadge = stats.showDoubleBadge)
            Spacer(Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
            StatRow(stringResource(R.string.kudos_stat_boxes_opened), stats.boxesOpened)
            StatRow(stringResource(R.string.kudos_stat_boxes_unopened), stats.boxesUnopened)
        }
        Spacer(Modifier.height(8.dp))
        OpenGiftButton(onOpenGift, enabled = stats.boxesUnopened > 0)
    }
}

/** Label Light 14/20 +0.25 white, value Bold 14/20 +0.25 gold on the right; the hearts row is 29 high for the badge. */
@Composable
private fun StatRow(label: String, value: Int, showDoubleBadge: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().heightIn(min = if (showDoubleBadge) 29.dp else 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium.fullLineBox(),
            color = colors.onBackground,
        )
        if (showDoubleBadge) {
            DoubleBadge()
            Spacer(Modifier.width(30.5.dp))
        }
        Text(
            text = rememberKudosNumber(value),
            style = kudosText(14.sp, 20.sp, FontWeight.Bold, 0.25.sp),
            color = colors.primary,
            textAlign = TextAlign.End,
        )
    }
}

/**
 * "mms_S_Group 435" (24x28.5, node 6885:9239): the flame (square 28.5, 1.9 left of the box, clipped) with "x2" (Bold 13.9, white, dark
 * 0.82 outline) 3 below the centre. Same on every row that shows it, read as "x2".
 */
@Composable
private fun DoubleBadge() {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.kudos_double_badge)
    val style = kudosText(13.923.sp, 18.564.sp, FontWeight.Bold)
    Box(Modifier.size(width = 24.dp, height = 28.541.dp).clip(RoundedCornerShape(0.dp)).clearAndSetSemantics { contentDescription = description }) {
        Image(
            painter = painterResource(R.drawable.kudos_x2_flame),
            contentDescription = null,
            modifier = Modifier.align(Alignment.TopStart).requiredSize(28.541.dp).offset(x = (-1.946).dp),
            contentScale = ContentScale.FillBounds,
        )
        Box(Modifier.align(Alignment.Center).offset(y = 3.dp)) {
            Text(stringResource(R.string.kudos_double_badge), style = style.copy(drawStyle = Stroke(width = 2f)), color = colors.onPrimary)
            Text(stringResource(R.string.kudos_double_badge), style = style, color = colors.onBackground)
        }
    }
}

/**
 * "Button" (312x40, gold fill, 4 radius, 12 padding): Medium 14/20 label, then the 24 gift icon, 8 apart; 48 high touch box.
 * Disabled when no Secret Box is left to open (spec D.2, TC_FUN_039). MoMorph has no disabled variant of this button, so it takes
 * the Material3 filled-button treatment: container onSurface at 12%, label and icon onSurface at 38%.
 */
@Composable
private fun OpenGiftButton(onClick: () -> Unit, enabled: Boolean) {
    val colors = MaterialTheme.colorScheme
    val container = if (enabled) colors.primary else colors.onSurface.copy(alpha = DisabledContainerAlpha)
    val content = if (enabled) colors.onPrimary else colors.onSurface.copy(alpha = DisabledContentAlpha)
    Box(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(container)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.kudos_open_gift), style = MaterialTheme.typography.labelLarge.fullLineBox(), color = content)
            Image(
                painter = painterResource(R.drawable.kudos_ic_gift),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                colorFilter = if (enabled) null else ColorFilter.tint(content),
            )
        }
    }
}

private const val DisabledContainerAlpha = 0.12f
private const val DisabledContentAlpha = 0.38f
