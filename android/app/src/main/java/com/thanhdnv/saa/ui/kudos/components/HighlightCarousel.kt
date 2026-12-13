package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thanhdnv.saa.R
import kotlinx.coroutines.launch

private val PageSpacing = 17.dp
private val FadeWidth = 79.dp

/**
 * Highlight carousel ("mms_B.2_HIGHLIGHT KUDOS" node 6885:9090) with its slide row ("mms_B.5_slide" node 6885:9098). 273 wide cards,
 * 17 apart, the current one centred so 34 of each neighbour peeks, with the "next" fades (79 wide, gradient from #00101A at the
 * edge, under the current card) and a 24 chevron on top of them. The pager is keyed by card id, so a heart change never resets it; it follows
 * [HighlightUi.page] and reports the page it settled on (swipe or a chevron). Previous / next are disabled at the ends.
 */
@Composable
internal fun HighlightCarousel(
    highlight: HighlightUi,
    onPageChanged: (page: Int) -> Unit,
    cardActions: KudosCardActions,
    modifier: Modifier = Modifier,
) {
    val cards = highlight.cards
    val pagerState = rememberPagerState(initialPage = highlight.page.coerceIn(0, cards.lastIndex)) { cards.size }
    val scope = rememberCoroutineScope()
    val modelPage by rememberUpdatedState(highlight.page)
    val report by rememberUpdatedState(onPageChanged)
    LaunchedEffect(highlight.page, cards.size) {
        val target = highlight.page.coerceIn(0, cards.lastIndex)
        if (pagerState.currentPage != target) pagerState.animateScrollToPage(target)
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { if (it != modelPage) report(it) }
    }
    val goTo: (Int) -> Unit = { page -> scope.launch { pagerState.animateScrollToPage(page) } }

    Column(modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val sidePadding = ((maxWidth - KudosCardWidth) / 2).coerceAtLeast(0.dp)
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = sidePadding),
                pageSize = PageSize.Fixed(KudosCardWidth),
                pageSpacing = PageSpacing,
                verticalAlignment = Alignment.Top,
                key = { cards[it].id },
            ) { index ->
                KudosCard(
                    card = cards[index],
                    onHashtagTap = cardActions.onHashtagTap,
                    onHeartTap = cardActions.onHeartTap,
                    onCopyLink = cardActions.onCopyLink,
                    onComingSoon = cardActions.onComingSoon,
                    onOpenDetail = cardActions.onOpenDetail,
                )
            }
            SideFade(forward = false, enabled = pagerState.currentPage > 0, sidePadding, Modifier.matchParentSize()) {
                goTo(pagerState.currentPage - 1)
            }
            SideFade(forward = true, enabled = pagerState.currentPage < cards.lastIndex, sidePadding, Modifier.matchParentSize()) {
                goTo(pagerState.currentPage + 1)
            }
        }
        SlideRow(pagerState, goTo)
    }
}

/**
 * "next" (79 wide, gradient from #00101A at the screen edge: stops 5.71 / 45.81 (50%) / 85.92 of the CSS gradient) + the chevron.
 * In the design the current card sits above the fade, so only the part outside the card ([sidePadding] wide, at most 79) is
 * drawn, with the gradient still measured over the full 79 from the screen edge. It spans the full pager height (the design's
 * 260 covers the card). The chevron (24 icon at 8 from the edge, 48 touch box centred on it) is not clipped by the fade.
 */
@Composable
private fun SideFade(forward: Boolean, enabled: Boolean, sidePadding: Dp, modifier: Modifier, onClick: () -> Unit) {
    val base = MaterialTheme.colorScheme.background
    val stops = if (forward) {
        arrayOf(0.1408f to Color.Transparent, 0.5419f to base.copy(alpha = 0.5f), 0.9429f to base)
    } else {
        arrayOf(0.0571f to base, 0.4581f to base.copy(alpha = 0.5f), 0.8592f to Color.Transparent)
    }
    val edge = if (forward) Alignment.CenterEnd else Alignment.CenterStart
    Box(modifier) {
        Box(
            Modifier
                .align(edge)
                .width(minOf(FadeWidth, sidePadding))
                .fillMaxHeight()
                .drawBehind {
                    val full = FadeWidth.toPx()
                    val startX = if (forward) size.width - full else 0f
                    drawRect(Brush.horizontalGradient(colorStops = stops, startX = startX, endX = startX + full))
                },
        )
        Box(
            Modifier
                .align(edge)
                .offset(x = if (forward) 4.dp else (-4).dp)
                .size(48.dp)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            ChevronIcon(forward, enabled)
        }
    }
}

@Composable
private fun ChevronIcon(forward: Boolean, enabled: Boolean) {
    Image(
        painter = painterResource(if (forward) R.drawable.kudos_ic_chevron_right else R.drawable.kudos_ic_chevron_left),
        contentDescription = null,
        modifier = Modifier.size(24.dp).alpha(if (enabled) 1f else 0.38f),
    )
}

/** Chevron, "n/m" (Bold 14/20 +0.25), chevron: 24 icons in 48 touch boxes, 8 apart (the design's 32 between 24 boxes). */
@Composable
private fun SlideRow(pagerState: PagerState, goTo: (Int) -> Unit) {
    val page = pagerState.currentPage
    val count = pagerState.pageCount
    val prev = stringResource(R.string.a11y_kudos_prev_page)
    val next = stringResource(R.string.a11y_kudos_next_page)
    val pageDescription = stringResource(R.string.a11y_kudos_page, page + 1, count)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        SlideButton(forward = false, enabled = page > 0, description = prev) { goTo(page - 1) }
        Text(
            text = stringResource(R.string.kudos_page_indicator, page + 1, count),
            modifier = Modifier.semantics { contentDescription = pageDescription },
            style = kudosText(14.sp, 20.sp, FontWeight.Bold, 0.25.sp),
            color = MaterialTheme.colorScheme.onBackground,
        )
        SlideButton(forward = true, enabled = page < count - 1, description = next) { goTo(page + 1) }
    }
}

@Composable
private fun SlideButton(forward: Boolean, enabled: Boolean, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        ChevronIcon(forward, enabled)
    }
}
