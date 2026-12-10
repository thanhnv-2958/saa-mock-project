package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.home.components.fullLineBox

/**
 * "mms_D.3_10 SUNNER nhận quà" (node 6885:9255, 336x195): same panel as the stats card; title Bold 14/20 gold centred, 12.7 apart,
 * then up to 10 rows (38 high, 12.7 apart): 32 avatar (1.48 white border) + name Bold 14/20 gold over the gift Regular 12/16 white,
 * 6.35 apart. No gifts: the title stays and "Chưa có dữ liệu" replaces the rows. Rows are not tappable.
 */
@Composable
internal fun KudosGiftList(gifts: List<KudosGiftUi>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainerLowest)
            .border(0.794.dp, colors.outline, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.701.dp),
    ) {
        Text(
            text = stringResource(R.string.kudos_gifts_title),
            modifier = Modifier.fillMaxWidth().semantics { heading() },
            style = kudosText(14.sp, 20.sp, FontWeight.Bold),
            color = colors.primary,
            textAlign = TextAlign.Center,
        )
        if (gifts.isEmpty()) {
            Text(
                text = stringResource(R.string.kudos_gifts_empty),
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyMedium.fullLineBox(),
                color = colors.onBackground,
                textAlign = TextAlign.Center,
            )
        } else {
            gifts.forEach { GiftRow(it) }
        }
    }
}

@Composable
private fun GiftRow(gift: KudosGiftUi) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().heightIn(min = 38.dp),
        horizontalArrangement = Arrangement.spacedBy(6.351.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KudosAvatar(gift.initials, size = 32.dp, border = 1.483.dp, textSize = 11.sp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.588.dp)) {
            Text(
                text = gift.sunnerName,
                style = kudosText(14.sp, 20.sp, FontWeight.Bold),
                color = colors.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = gift.giftName,
                style = kudosText(12.sp, 16.sp),
                color = colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
