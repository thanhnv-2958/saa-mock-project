package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/**
 * Award card (node 6885:9033, 160x298): 160 artwork with 11.43 radius, 0.45 gold border and glow, then name (Medium 14,
 * gold), description (Light 14/20, clipped to 3 lines with an ellipsis) and the "Chi tiết" link, 12 apart.
 */
@Composable
internal fun AwardCard(card: AwardCardUi, onDetailClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val artShape = RoundedCornerShape(11.429.dp)
    Column(modifier.width(160.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Image(
            painter = painterResource(card.imageRes),
            contentDescription = null, // decorative: the name below is read with the "Chi tiết" link
            modifier = Modifier
                .size(160.dp)
                .shadow(2.857.dp, artShape, ambientColor = colors.secondary, spotColor = colors.secondary)
                .clip(artShape)
                .border(0.455.dp, colors.primary, artShape),
            contentScale = ContentScale.FillBounds,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(card.name, style = MaterialTheme.typography.labelLarge.fullLineBox(), color = colors.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = card.description,
                style = MaterialTheme.typography.bodyMedium.fullLineBox(),
                color = colors.onBackground,
                minLines = 3,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HomeActionButton(
            label = stringResource(R.string.home_award_detail),
            onClick = onDetailClick,
            style = HomeButtonStyle.Plain,
            contentDescription = stringResource(R.string.home_award_detail_a11y, card.name),
        )
    }
}
