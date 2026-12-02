package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/**
 * Awards block (node 6885:9030): header always drawn, then the horizontally scrolling card list (16 apart, 20 side
 * padding) or its loading / empty / blank state. The list area is 298 high (card height).
 */
@Composable
internal fun AwardsSection(
    awards: AwardsBlockUi,
    onAwardDetailClick: (AwardCardUi) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        HomeSectionHeader(
            eyebrow = stringResource(R.string.home_awards_eyebrow),
            title = stringResource(R.string.home_awards_title),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        when (awards) {
            AwardsBlockUi.Loading -> HomeLoadingIndicator(height = 298.dp)
            is AwardsBlockUi.Blank -> if (awards.showReloadHint) HomeReloadHint(Modifier.padding(horizontal = 20.dp))
            AwardsBlockUi.NoAwards -> Text(
                text = stringResource(R.string.home_awards_empty),
                modifier = Modifier.padding(horizontal = 20.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            is AwardsBlockUi.Content -> LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(awards.cards, key = { it.key }) { card ->
                    AwardCard(card, onDetailClick = { onAwardDetailClick(card) })
                }
            }
        }
    }
}
