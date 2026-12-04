package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/**
 * A page whose [header] stays pinned at the top while the rest scrolls under it (F003 FR-217: Home and Awards).
 *
 * The header is measured first and the page starts with a spacer of exactly its height, so at scroll 0 the layout is the
 * one of a header scrolling with the page, pixel for pixel; scrolling to an element's y inside [content] brings it right
 * under the header. Measuring in the same pass (not after a frame) keeps the page from flashing under the header and
 * keeps a restored [scrollState] from being clamped. [background] is the page art behind [content]; it scrolls too.
 * Once the page has scrolled, a backdrop in the app background colour at [SCRIM_ALPHA] sits behind the header, from the
 * status bar down: [StatusBarScrim] already veils the status bar with the same colour, so the two read as one band.
 * The header owns the touches in its area, so a scroll or a pull starts below it; the pull-to-refresh indicator comes
 * out from under the header's bottom edge.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinnedHeaderScreen(
    scrollState: ScrollState,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    header: @Composable () -> Unit,
    background: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val pullState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize().background(colors.background),
        state = pullState,
        indicator = {}, // placed below the measured header by PinnedHeaderLayout
    ) {
        PinnedHeaderLayout(
            header = { HeaderWithBackdrop(scrollState, header) },
            page = { headerHeight ->
                Box(Modifier.fillMaxWidth().verticalScroll(scrollState)) {
                    background()
                    Column(Modifier.fillMaxWidth()) {
                        Spacer(Modifier.height(headerHeight))
                        content()
                    }
                }
            },
            indicator = { headerHeight ->
                Box(Modifier.fillMaxWidth().padding(top = headerHeight), contentAlignment = Alignment.TopCenter) {
                    PullToRefreshDefaults.Indicator(
                        state = pullState,
                        isRefreshing = isRefreshing,
                        containerColor = colors.surfaceContainer,
                        color = colors.primary,
                    )
                }
            },
        )
    }
}

private enum class PinnedSlot { Header, Page, Indicator }

/** Measures [header] first, then [page] and [indicator] with its height; draws page, header, indicator in that order. */
@Composable
private fun PinnedHeaderLayout(
    header: @Composable () -> Unit,
    page: @Composable (headerHeight: Dp) -> Unit,
    indicator: @Composable (headerHeight: Dp) -> Unit,
) {
    SubcomposeLayout(Modifier.fillMaxSize()) { constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val headers = subcompose(PinnedSlot.Header, header).map { it.measure(loose) }
        val headerHeight = (headers.maxOfOrNull { it.height } ?: 0).toDp()
        val pages = subcompose(PinnedSlot.Page) { page(headerHeight) }.map { it.measure(loose) }
        val indicators = subcompose(PinnedSlot.Indicator) { indicator(headerHeight) }.map { it.measure(loose) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            pages.forEach { it.place(0, 0) }
            headers.forEach { it.place(0, 0) }
            indicators.forEach { it.place(0, 0) }
        }
    }
}

/**
 * [header] over the backdrop, which only shows while the page is scrolled (read at draw time: no recomposition). The
 * header owns every touch in its area: a tap there never reaches the page scrolled under it, and its small icons keep
 * their 48 touch area (a direct hit on the page behind would otherwise win over the near hit on a 32 icon).
 */
@Composable
private fun HeaderWithBackdrop(scrollState: ScrollState, header: @Composable () -> Unit) {
    val backdrop = MaterialTheme.colorScheme.background.copy(alpha = SCRIM_ALPHA)
    val statusBarPx = WindowInsets.statusBars.getTop(LocalDensity.current).toFloat()
    Box(
        Modifier
            .pointerInput(Unit) { } // no gesture: being hit is what keeps touches off the page
            .drawBehind {
                if (scrollState.value > 0) {
                    val top = statusBarPx.coerceAtMost(size.height)
                    drawRect(backdrop, topLeft = Offset(0f, top), size = Size(size.width, size.height - top))
                }
            },
    ) {
        header()
    }
}
