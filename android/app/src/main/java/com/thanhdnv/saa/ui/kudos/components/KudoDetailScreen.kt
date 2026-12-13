package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/**
 * "[iOS] Sun*Kudos_View kudo" (node 6885:10128 and the anonymous variant 6885:10194, 375 wide): the key-visual behind everything, the
 * pinned top bar (back + "Kudo", the All Kudos bar), and under it the only part that scrolls: the Kudos card (full content, every
 * hashtag, 0..5 images, heart + Copy Link), 21 under the bar and 20 from the sides. Every state sits in the same scroll column so a
 * pull refreshes in all of them: spinner, reload hint, not-found text or the card. A tap on an image opens the full-screen viewer
 * over everything, shell bars included. The shell draws the bottom bar; no shell header here. [scrollState] is hoisted by the route.
 */
@Composable
fun KudoDetailScreen(
    ui: KudoDetailScreenUi,
    scrollState: ScrollState,
    actions: KudoDetailActions,
    imageContent: KudoImageContent,
    modifier: Modifier = Modifier,
) {
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    KudoDetailScreenContent(ui, scrollState, actions, imageContent, statusBarHeight, modifier)
}

/** The screen with the status-bar height as a parameter, so previews can stand in for the system inset. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KudoDetailScreenContent(
    ui: KudoDetailScreenUi,
    scrollState: ScrollState,
    actions: KudoDetailActions,
    imageContent: KudoImageContent,
    statusBarHeight: Dp,
    modifier: Modifier = Modifier,
) {
    var viewerIndex by rememberSaveable { mutableStateOf<Int?>(null) } // null = closed; the tapped image, 0-based
    val detail = (ui.content as? KudosBlockUi.Content)?.value
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KudosBackground(Modifier.align(Alignment.TopStart))
        Column(Modifier.fillMaxSize()) {
            AllKudosTopBar(statusBarHeight, actions.onBack, title = stringResource(R.string.kudo_detail_title))
            PullToRefreshBox(isRefreshing = ui.isRefreshing, onRefresh = actions.onRefresh, modifier = Modifier.weight(1f)) {
                Column(Modifier.fillMaxSize().verticalScroll(scrollState).testTag("kudoDetailScroll")) {
                    // Design: the card (6885:10147) is 113 from the top, the title row (47..89) is centred at 68: 45 below the title. Our
                    // row is 48 high, the title 24 above its bottom edge, so the card starts 21 under the bar.
                    Spacer(Modifier.height(21.dp))
                    KudosBlock(ui.content, loadingHeight = DetailStateHeight) { value ->
                        if (value == null) {
                            KudoDetailNotFound()
                        } else {
                            KudoDetailCard(value, actions, imageContent, onOpenImage = { viewerIndex = it }, Modifier.padding(horizontal = 20.dp))
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
        val images = detail?.images.orEmpty()
        val start = viewerIndex
        // A refresh that dropped the tapped image (or the card) closes the viewer for good instead of reopening it later.
        LaunchedEffect(start, images.size) { if (start != null && start !in images.indices) viewerIndex = null }
        if (start != null && start in images.indices) {
            KudoImageViewer(images, start, imageContent, onClose = { viewerIndex = null })
        }
    }
}
