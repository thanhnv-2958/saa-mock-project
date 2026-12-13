package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thanhdnv.saa.R

internal val KudosCardWidth = 273.dp

/**
 * "mms_B.3_KUDO - Highlight" (node 6885:9092, 273x255; the same card in Highlight and in All Kudos): #FFF8E1 fill, 1 light-gold
 * border, 8 radius, 8 / 11.5 padding (the 1 border sits inside the 12 of the design). Top to bottom, 8 apart: people row (62),
 * 0.46 gold rule, content (121), rule, action row. The action row is 48 high (touch targets), so the 8 above it and the 8 padding
 * below it are dropped: the card is 263 instead of 255. A tap on the card or on "Xem chi tiết" opens the Kudos detail; a person shows "Sắp ra mắt".
 */
@Composable
internal fun KudosCard(
    card: KudosCardUi,
    onHashtagTap: (hashtagId: String) -> Unit,
    onHeartTap: (kudosId: String) -> Unit,
    onCopyLink: (kudosId: String) -> Unit,
    onComingSoon: () -> Unit,
    onOpenDetail: (kudosId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier
            .width(KudosCardWidth)
            .clip(shape)
            .background(colors.surfaceContainerHighest)
            .clickable(onClick = { onOpenDetail(card.id) })
            .border(1.dp, colors.primary, shape)
            .padding(start = 11.5.dp, end = 11.5.dp, top = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            KudosCardPerson(card.sender, onComingSoon)
            Image(
                painter = painterResource(R.drawable.kudos_ic_send_arrow),
                contentDescription = null,
                modifier = Modifier.align(Alignment.Top).padding(top = 7.406.dp).size(16.dp),
            )
            KudosCardPerson(card.receiver, onComingSoon)
        }
        KudosCardRule(Modifier.padding(vertical = 8.dp))
        KudosCardContent(card, onHashtagTap)
        KudosCardRule(Modifier.padding(top = 8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            KudosHeartButton(card.heart, onClick = { onHeartTap(card.id) })
            Row(horizontalArrangement = Arrangement.spacedBy(3.703.dp), verticalAlignment = Alignment.CenterVertically) {
                val copyDescription = stringResource(R.string.a11y_kudos_copy_link, card.receiver.name)
                KudosCardActionButton(
                    label = stringResource(R.string.kudos_copy_link),
                    icon = R.drawable.kudos_ic_copy_link,
                    description = copyDescription,
                    onClick = { onCopyLink(card.id) },
                )
                KudosCardActionButton(
                    label = stringResource(R.string.kudos_card_detail),
                    icon = R.drawable.kudos_ic_arrow_outward_dark,
                    description = stringResource(R.string.a11y_kudos_card_detail, card.receiver.name),
                    onClick = { onOpenDetail(card.id) },
                )
            }
        }
    }
}

/** "Rectangle 14 / 15": 250 wide, 0.463 thick, light gold. */
@Composable
internal fun KudosCardRule(modifier: Modifier = Modifier) {
    Spacer(modifier.fillMaxWidth().height(0.463.dp).background(MaterialTheme.colorScheme.primary))
}

/** "Button" (79x24 / 90x24): 4 padding, 2 radius, 10/11.1 Medium label and the 16 icon 4 apart; 48 high touch target. */
@Composable
internal fun KudosCardActionButton(label: String, icon: Int, description: String, onClick: () -> Unit) {
    Row(
        Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(2.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = kudosText(10.sp, 11.109.sp, FontWeight.Medium, 0.069.sp),
            color = MaterialTheme.colorScheme.onPrimary,
            maxLines = 1,
        )
        Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(16.dp))
    }
}
