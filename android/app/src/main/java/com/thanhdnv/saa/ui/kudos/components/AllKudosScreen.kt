package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.home.components.HomeSectionHeader

/**
 * "[iOS] Sun*Kudos_All Kudos" (node 6891:15995, 375 wide): the key-visual behind everything, the pinned top bar (back + "All Kudos"),
 * the pinned title block, and the list, the only part that scrolls. The shell draws the bottom bar and no shell header is shown here.
 * [listState] is hoisted: the route watches it for load-more and keeps it across rotation.
 */
@Composable
fun AllKudosScreen(
    ui: AllKudosScreenUi,
    listState: LazyListState,
    actions: AllKudosActions,
    modifier: Modifier = Modifier,
) {
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    AllKudosScreenContent(ui, listState, actions, statusBarHeight, modifier)
}

/** The screen with the status-bar height as a parameter, so previews can stand in for the system inset. */
@Composable
internal fun AllKudosScreenContent(
    ui: AllKudosScreenUi,
    listState: LazyListState,
    actions: AllKudosActions,
    statusBarHeight: Dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KudosBackground(Modifier.align(Alignment.TopStart))
        Column(Modifier.fillMaxSize()) {
            AllKudosTopBar(statusBarHeight, actions.onBack)
            // Design: title block (node 6891:16644, x 20, 335x53) starts 24 under the 42 top bar; the bar is 48 high here, so 18.
            Spacer(Modifier.height(18.dp))
            HomeSectionHeader(
                eyebrow = stringResource(R.string.home_awards_eyebrow),
                title = stringResource(R.string.kudos_title_all),
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            AllKudosCardList(ui, listState, actions, Modifier.weight(1f))
        }
    }
}
