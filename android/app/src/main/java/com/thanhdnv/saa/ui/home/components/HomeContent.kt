package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/**
 * Home body (design [iOS] Home OuH1BUTYT0, 375 wide, scrolling). The [header] is pinned above the page and the page
 * scrolls under it (F003 FR-217, [PinnedHeaderScreen]); at the top of the page this is the approved layout unchanged.
 * The key-visual background sits behind the top 812 and scrolls with the page. Pull-to-refresh shows its indicator
 * below the header while [HomeContentUi.isRefreshing]; the content stays.
 * The 32 at the end is the gap above the bottom bar (design: content ends at y 1838, bar starts at 1870).
 * The "Root Further" note is a 333x240 text box in the design (node 6885:9029, 12 lines): it is at least that high,
 * and grows when a language needs more lines.
 */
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
    PinnedHeaderScreen(
        scrollState = scrollState,
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        header = header,
        background = { HomeBackground() },
        modifier = modifier,
    ) {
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

private val NOTE_MIN_HEIGHT = 240.dp
