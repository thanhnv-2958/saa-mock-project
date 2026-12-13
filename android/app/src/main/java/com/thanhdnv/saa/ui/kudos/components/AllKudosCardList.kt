package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.home.components.HomeLoadingIndicator
import com.thanhdnv.saa.ui.home.components.HomeReloadHint

private val FirstPageLoadingHeight = 300.dp // same reserve as the Kudos tab's list block

/**
 * "Danh sách Kudo" (node 6891:16170): the Kudos cards, 12 apart and centred, the first 16 under the title block (6891:16644 ends y 166,
 * the list starts y 182); the only part of the screen that scrolls. Every state stays one lazy list so a pull anywhere refreshes:
 * spinner / reload hint / empty text are single items. Test tags: `allKudosList`, `allKudosCard:<id>`, `allKudosLoadingMore`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AllKudosCardList(
    ui: AllKudosScreenUi,
    listState: LazyListState,
    actions: AllKudosActions,
    modifier: Modifier = Modifier,
) {
    PullToRefreshBox(isRefreshing = ui.isRefreshing, onRefresh = actions.onRefresh, modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("allKudosList"),
            state = listState,
            contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (val list = ui.list) {
                KudosBlockUi.Loading -> item(key = "all-kudos-loading") { HomeLoadingIndicator(FirstPageLoadingHeight) }
                is KudosBlockUi.Blank -> if (list.showReloadHint) {
                    item(key = "all-kudos-reload-hint") { HomeReloadHint(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) }
                }
                is KudosBlockUi.Content -> pageItems(list.value, actions)
            }
        }
    }
}

private fun LazyListScope.pageItems(page: AllKudosPageUi, actions: AllKudosActions) {
    if (page.cards.isEmpty()) {
        item(key = "all-kudos-empty") { KudosEmptyText(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) }
        return
    }
    items(items = page.cards, key = { it.id }) { card ->
        KudosCard(
            card = card,
            onHashtagTap = { actions.onComingSoon() }, // never a filter here
            onHeartTap = actions.onHeartTap,
            onCopyLink = actions.onCopyLink,
            onComingSoon = actions.onComingSoon,
            onOpenDetail = actions.onOpenKudoDetail,
            modifier = Modifier.testTag("allKudosCard:" + card.id),
        )
    }
    if (page.loadingMore) item(key = "all-kudos-loading-more") { AllKudosLoadingMore() }
}

/** Small spinner after the last card while the next page loads. The design has no such element: size and room are ours. */
@Composable
private fun AllKudosLoadingMore() {
    val description = stringResource(R.string.a11y_home_loading)
    Box(Modifier.fillMaxWidth().height(48.dp).testTag("allKudosLoadingMore"), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            modifier = Modifier.size(24.dp).semantics { contentDescription = description },
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 2.dp,
        )
    }
}
