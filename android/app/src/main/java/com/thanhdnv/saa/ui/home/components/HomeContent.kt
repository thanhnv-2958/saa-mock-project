package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/**
 * Home body (design [iOS] Home OuH1BUTYT0, 375 wide, scrolling). The [header] is the first item of the scrolling
 * column (it scrolls away with the content); the key-visual background sits behind the top 812 and scrolls too.
 * Pull-to-refresh shows its indicator at the top while [HomeContentUi.isRefreshing]; the content stays.
 * The 32 at the end is the gap above the bottom bar (design: content ends at y 1838, bar starts at 1870).
 * The "Root Further" note is a 333x240 text box in the design (node 6885:9029, 12 lines): it is at least that high,
 * and grows when a language needs more lines.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    state: HomeContentUi,
    scrollState: ScrollState,
    onRefresh: () -> Unit,
    onTap: (HomeTapTarget) -> Unit,
    onAwardDetailClick: (AwardCardUi) -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val pullState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize().background(colors.background),
        state = pullState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = state.isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding(),
                containerColor = colors.surfaceContainer,
                color = colors.primary,
            )
        },
    ) {
        Box(Modifier.fillMaxWidth().verticalScroll(scrollState)) {
            HomeBackground(Modifier.align(Alignment.TopStart))
            Column(Modifier.fillMaxWidth()) {
                header()
                Spacer(Modifier.height(40.dp))
                HomeHeroSection(state.showComingSoon, state.event, onTap)
                Spacer(Modifier.height(40.dp))
                Text(
                    text = stringResource(R.string.home_root_further_body),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = NOTE_MIN_HEIGHT)
                        .padding(start = 20.dp, end = 22.dp),
                    style = MaterialTheme.typography.bodyMedium.fullLineBox(),
                    color = colors.onBackground,
                )
                Spacer(Modifier.height(48.dp))
                AwardsSection(state.awards, onAwardDetailClick)
                Spacer(Modifier.height(48.dp))
                KudosSection(onDetailClick = { onTap(HomeTapTarget.KudosDetail) })
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

private val NOTE_MIN_HEIGHT = 240.dp
