package com.thanhdnv.saa.ui.kudos.components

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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/**
 * The card of "[iOS] Sun*Kudos_View kudo" (6885:10128 / ẩn danh 6885:10194, "mms_B.3_KUDO - Highlight" 6885:10148 / 6885:10214, x 20,
 * 335 wide): #FFF8E1 fill, 1 light-gold border, 8 radius, 12 left and right and 8 top and bottom padding. Top to bottom: the people row
 * spread (sender left, arrow in the middle, receiver right; 62 high), a 0.5 gold rule 8 below it, the content block (time, title, message
 * box, the 0..5 image strip, every hashtag; 8 apart), the action row and, under it, the second 0.5 gold rule (6885:10191). The action
 * row has the heart and Copy Link only: the design's "Xem chi tiết" is dropped on purpose (D032). The card body is not clickable. The
 * sender is the anonymous variant when `sender.isAnonymous`. Sender, receiver and hashtags go to [KudoDetailActions.onComingSoon]
 * (a hashtag never filters). Test tag: `kudoDetailCard`.
 *
 * The action row is 24 high in the design (hearts 6885:10177, buttons 6885:10180). The heart and the buttons are 48 high touch targets
 * (their own rule), so the row is 48 with the 24 content centred and no 8 gaps around it: the drawn row ends up 4 lower than the design
 * and the card 8 taller.
 */
@Composable
internal fun KudoDetailCard(
    detail: KudoDetailCardUi,
    actions: KudoDetailActions,
    imageContent: KudoImageContent,
    onOpenImage: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val card = detail.card
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainerHighest)
            .border(1.dp, colors.primary, shape)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("kudoDetailCard"),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            KudosCardPerson(card.sender, actions.onComingSoon, detail = true)
            Image(
                painter = painterResource(R.drawable.kudos_ic_send_arrow),
                contentDescription = null,
                modifier = Modifier.align(Alignment.Top).padding(top = 7.406.dp).size(16.dp),
            )
            KudosCardPerson(card.receiver, actions.onComingSoon, detail = true)
        }
        DetailRule(Modifier.padding(vertical = 8.dp))
        KudosCardContent(
            card = card,
            onHashtagTap = { actions.onComingSoon() },
            expanded = true,
            belowMessage = if (detail.images.isEmpty()) null else ({ KudoImageStrip(detail.images, imageContent, onOpenImage) }),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            KudosHeartButton(card.heart, onClick = { actions.onHeartTap(card.id) })
            KudosCardActionButton(
                label = stringResource(R.string.kudos_copy_link),
                icon = R.drawable.kudos_ic_copy_link,
                description = stringResource(R.string.a11y_kudos_copy_link, card.receiver.name),
                onClick = { actions.onCopyLink(card.id) },
            )
        }
        DetailRule()
    }
}

/** "Rectangle 15 / 14" (6885:10154, 6885:10191): 311 wide, 0.5 thick, #FFEA9E. */
@Composable
private fun DetailRule(modifier: Modifier = Modifier) {
    Spacer(modifier.fillMaxWidth().height(0.5.dp).background(MaterialTheme.colorScheme.primary))
}
