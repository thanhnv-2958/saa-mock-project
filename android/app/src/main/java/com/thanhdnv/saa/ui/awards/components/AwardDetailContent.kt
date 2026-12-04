package com.thanhdnv.saa.ui.awards.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.home.components.fullLineBox

/**
 * Selected award (node 6885:10765, 335 wide, 16 between blocks, 20 side padding): picture, name + description, divider,
 * quantity and, when the award has prizes, divider + one value block per prize. [onImagePlaced] is called when the picture
 * (the "image block" the menu scrolls to) is placed, so the body can track where it is.
 */
@Composable
internal fun AwardDetailContent(
    award: AwardDetailUi,
    onImagePlaced: (LayoutCoordinates) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AwardPicture(award.imageRes, onImagePlaced)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTitle(R.drawable.ic_award_target, award.name, isHeading = true)
            Text(
                text = award.description,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyMedium.fullLineBox(),
                color = colors.onBackground,
            )
        }
        Divider()
        InfoBlock(R.drawable.ic_award_diamond, R.string.awards_quantity_label) {
            ValueLine(value = award.quantity, suffix = award.quantityUnit, gap = 4.dp)
        }
        if (award.prizes.isNotEmpty()) {
            Divider()
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                award.prizes.forEach { prize ->
                    InfoBlock(R.drawable.ic_award_medal, R.string.awards_prize_label) {
                        ValueLine(value = prize.amount, suffix = prize.note, gap = 8.dp)
                    }
                }
            }
        }
    }
}

/**
 * Picture-Award (node 6885:10766, 160x160): same artwork frame as the Home card - 11.43 radius, 0.45 gold border, 2.86
 * gold glow. Decorative: the name is read right below it.
 */
@Composable
private fun AwardPicture(@DrawableRes imageRes: Int, onPlaced: (LayoutCoordinates) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(11.429.dp)
    Image(
        painter = painterResource(imageRes),
        contentDescription = null,
        modifier = Modifier
            .onPlaced(onPlaced)
            .size(160.dp)
            .shadow(2.857.dp, shape, ambientColor = colors.secondary, spotColor = colors.secondary)
            .clip(shape)
            .border(0.455.dp, colors.primary, shape),
        contentScale = ContentScale.FillBounds,
    )
}

/** 24 icon + gold Bold 14/20 text, 8 apart (nodes 6885:10768 / 10774 / 10782). */
@Composable
private fun IconTitle(@DrawableRes iconRes: Int, text: String, isHeading: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(24.dp))
        Text(
            text = text,
            modifier = Modifier.weight(1f).then(if (isHeading) Modifier.semantics { heading() } else Modifier),
            style = MaterialTheme.typography.labelLarge.fullLineBox(),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** Label row over a value row, 12 apart (nodes 6885:10773 / 10781, 335x60). */
@Composable
private fun InfoBlock(@DrawableRes iconRes: Int, @StringRes labelRes: Int, value: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IconTitle(iconRes, stringResource(labelRes))
        value()
    }
}

/** Bold 18/24 value (+0.5) then Light 14/20 suffix (+0.25), [gap] apart: "01" "Cá nhân" / "15.000.000 VNĐ" "cho giải cá nhân". */
@Composable
private fun ValueLine(value: String, suffix: String, gap: Dp) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.fullLineBox(),
            fontWeight = FontWeight.Bold,
            color = colors.onBackground,
        )
        Text(
            text = suffix,
            modifier = Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.bodyMedium.fullLineBox(),
            color = colors.onBackground,
        )
    }
}

@Composable
private fun Divider() {
    Spacer(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
}
