package com.thanhdnv.saa.ui.kudos

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import com.thanhdnv.saa.kudos.AllKudosPaging
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

/**
 * Asks for the next All Kudos page (F005 A20, ALG-004) when the last item on screen comes within the load-ahead of the
 * end of the [cardCount] cards ([AllKudosPaging.isNearEnd]; the cards are the list's first items). It fires once per
 * approach: on reaching the end zone, or when new cards land while the user is still in it. Staying there after a
 * failed page fires nothing, so a failure never loops; scrolling out and back fires once more (FR-274). Whether a page
 * may load at all (list loaded, not refreshing, tail idle) is the ViewModel's call (SM-003), not this effect's.
 */
@Composable
internal fun AllKudosLoadMoreEffect(listState: LazyListState, cardCount: Int, onLoadMore: () -> Unit) {
    val count by rememberUpdatedState(cardCount)
    val loadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState) {
        snapshotFlow {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            count.takeIf { AllKudosPaging.isNearEnd(lastVisible, it) } // null: out of the end zone
        }
            .distinctUntilChanged()
            .filterNotNull()
            .collect { loadMore() }
    }
}
