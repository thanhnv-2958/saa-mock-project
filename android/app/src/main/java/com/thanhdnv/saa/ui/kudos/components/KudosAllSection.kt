package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.home.components.HomeSectionHeader
import com.thanhdnv.saa.ui.home.components.fullLineBox

/**
 * "mms_C_All kudos" (node 6885:9220): header (53), 24, stats card and gift list (one block, 20 apart), 20, then the Kudos list (one
 * block): the 3 newest cards (12 apart) and "View all Kudos". The two blocks load independently, each with its own spinner / hint.
 */
@Composable
internal fun KudosAllSection(
    stats: KudosBlockUi<KudosStatsUi>,
    allKudos: KudosBlockUi<List<KudosCardUi>>,
    actions: KudosBodyActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        HomeSectionHeader(
            eyebrow = stringResource(R.string.home_awards_eyebrow),
            title = stringResource(R.string.kudos_title_all),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(24.dp))
        KudosBlock(stats, loadingHeight = 246.dp) { value ->
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                KudosStatsCard(value, actions.onComingSoon)
                KudosGiftList(value.gifts)
            }
        }
        Spacer(Modifier.height(20.dp))
        KudosBlock(allKudos, loadingHeight = 300.dp) { cards -> AllKudosList(cards, actions) }
    }
}

/** "Danh sách Kudo" (node 6891:15986, 12 apart, centred): cards, then "View all Kudos"; no cards = the empty text. */
@Composable
private fun AllKudosList(cards: List<KudosCardUi>, actions: KudosBodyActions) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (cards.isEmpty()) {
            KudosEmptyText(Modifier.fillMaxWidth().padding(horizontal = 20.dp))
        } else {
            val cardActions = actions.cardActions()
            cards.forEach { card ->
                KudosCard(card, cardActions.onHashtagTap, cardActions.onHeartTap, cardActions.onCopyLink, cardActions.onComingSoon, cardActions.onOpenDetail)
            }
        }
        ViewAllButton(actions.onViewAllKudos)
    }
}

/** "Button" (136x32, no fill): Medium 14/20 label and the 24 arrow, 8 apart. 48 high touch box (4 of its slack comes off the gap above). */
@Composable
private fun ViewAllButton(onClick: () -> Unit) {
    Row(
        Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 136.dp)
            .clip(RoundedCornerShape(4.dp))
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.kudos_view_all), style = MaterialTheme.typography.labelLarge.fullLineBox(), color = MaterialTheme.colorScheme.onBackground)
        Image(
            painter = painterResource(R.drawable.ic_arrow_outward),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onBackground),
        )
    }
}
