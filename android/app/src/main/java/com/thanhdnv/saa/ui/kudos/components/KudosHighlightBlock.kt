package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.home.components.HomeSectionHeader

/**
 * "mms_B_Highlight" (node 6885:9084, 335 wide at x 20): eyebrow + "HIGHLIGHT KUDOS" title (53), the two filter buttons, the carousel
 * and the slide row. The design's 16 / 24 gaps around the 40 filter row become 12 / 20 around the 48 touch row. The header and the
 * filters stay in every state; only the carousel area shows the spinner / hint / empty text. [menusInitiallyExpanded] is for previews:
 * 0 none, 1 hashtag menu, 2 department menu.
 */
@Composable
internal fun KudosHighlightBlock(
    highlight: KudosBlockUi<HighlightUi>,
    filters: KudosFiltersUi,
    actions: KudosBodyActions,
    modifier: Modifier = Modifier,
    menuInitiallyExpanded: Int = 0,
) {
    Column(modifier.fillMaxWidth()) {
        HomeSectionHeader(
            eyebrow = stringResource(R.string.home_awards_eyebrow),
            title = stringResource(R.string.kudos_title_highlight),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KudosFilterDropdown(
                placeholder = stringResource(R.string.kudos_filter_hashtag),
                options = filters.hashtags,
                selectedValue = filters.selectedHashtagId,
                onSelected = actions.onHashtagSelected,
                initiallyExpanded = menuInitiallyExpanded == 1,
            )
            KudosFilterDropdown(
                placeholder = stringResource(R.string.kudos_filter_department),
                options = filters.departments,
                selectedValue = filters.selectedDepartment,
                onSelected = actions.onDepartmentSelected,
                initiallyExpanded = menuInitiallyExpanded == 2,
            )
        }
        Spacer(Modifier.height(20.dp))
        KudosBlock(highlight, loadingHeight = 260.dp) { value ->
            if (value.cards.isEmpty()) {
                KudosEmptyText(Modifier.padding(horizontal = 20.dp))
            } else {
                HighlightCarousel(value, actions.onHighlightPageChanged, actions.cardActions())
            }
        }
    }
}

/** "Hiện tại chưa có Kudos nào." (E26), Light 14/20 like the Home / Awards empty text. */
@Composable
internal fun KudosEmptyText(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.kudos_empty),
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
}
