package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.theme.SaaTheme

private const val DESIGN_W = 375
private const val DESIGN_H = 812
private const val BOTTOM_SCROLL_PX = 4000 // clamped to the end of the content

/** Previews of the whole body at the design width. The preview has no system bars, so a 44 spacer stands in for the iOS status bar. */
@Composable
private fun HomeBody(
    state: HomeContentUi = PreviewHomeContent,
    language: AppLanguage = AppLanguage.VN,
    hasUnread: Boolean = false,
    scrollState: ScrollState = ScrollState(0),
) = SaaTheme {
    HomeContent(
        state = state,
        scrollState = scrollState,
        onRefresh = {},
        onTap = {},
        onAwardDetailClick = {},
        header = {
            Column {
                Spacer(Modifier.height(44.dp))
                ShellHeader(language, {}, {}, {}, hasUnread)
            }
        },
    )
}

@Preview(name = "Home - top (VN)", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun HomeTopPreview() = HomeBody(hasUnread = true)

@Preview(name = "Home - bottom (VN)", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun HomeBottomPreview() = HomeBody(scrollState = ScrollState(BOTTOM_SCROLL_PX))

@Preview(name = "Home - top (EN)", widthDp = DESIGN_W, heightDp = DESIGN_H, locale = "en")
@Composable
private fun HomeTopEnglishPreview() = HomeBody(language = AppLanguage.EN)

@Preview(name = "Home - top (JA)", widthDp = DESIGN_W, heightDp = DESIGN_H, locale = "ja")
@Composable
private fun HomeTopJapanesePreview() = HomeBody(language = AppLanguage.JA)

@Preview(name = "Event - loading", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun EventLoadingPreview() = HomeBody(PreviewHomeContent.copy(event = EventBlockUi.Loading))

@Preview(name = "Event - blank + hint", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun EventBlankPreview() = HomeBody(PreviewHomeContent.copy(event = EventBlockUi.Blank(showReloadHint = true)))

@Preview(name = "Countdown 00, no Coming soon", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun CountdownZeroPreview() = HomeBody(
    PreviewHomeContent.copy(
        showComingSoon = false,
        event = PreviewEventContent.copy(days = "00", hours = "00", minutes = "00"),
    ),
)

@Preview(name = "Pull to refresh - refreshing", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun RefreshingPreview() = HomeBody(PreviewHomeContent.copy(isRefreshing = true))

@Preview(name = "Awards - loading", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun AwardsLoadingPreview() = HomeBody(PreviewHomeContent.copy(awards = AwardsBlockUi.Loading), scrollState = ScrollState(BOTTOM_SCROLL_PX))

@Preview(name = "Awards - none", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun AwardsNonePreview() = HomeBody(PreviewHomeContent.copy(awards = AwardsBlockUi.NoAwards), scrollState = ScrollState(BOTTOM_SCROLL_PX))

@Preview(name = "Awards - blank + hint", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun AwardsBlankPreview() = HomeBody(
    PreviewHomeContent.copy(awards = AwardsBlockUi.Blank(showReloadHint = true)),
    scrollState = ScrollState(BOTTOM_SCROLL_PX),
)

@Preview(name = "Header - unread dot", widthDp = DESIGN_W, heightDp = 104)
@Composable
private fun HeaderUnreadPreview() = SaaTheme {
    Box(Modifier.width(DESIGN_W.dp).background(MaterialTheme.colorScheme.background)) {
        Column {
            Spacer(Modifier.height(44.dp))
            ShellHeader(AppLanguage.VN, {}, {}, {}, hasUnread = true)
        }
    }
}

@Preview(name = "Bottom bar - Profile selected", widthDp = DESIGN_W, heightDp = 72)
@Composable
private fun BottomBarProfilePreview() = SaaTheme {
    Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
        ShellBottomBar(selected = BottomTab.Profile, onTabClick = {})
    }
}

@Preview(name = "Bottom bar + FAB (Home selected)", widthDp = DESIGN_W, heightDp = 160)
@Composable
private fun BottomBarWithFabPreview() = SaaTheme {
    Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
        Column {
            Box(Modifier.fillMaxWidth().padding(20.dp)) { HomeFab({}, {}, Modifier.padding(start = 246.dp)) }
            Spacer(Modifier.height(32.dp))
            ShellBottomBar(selected = BottomTab.Saa2025, onTabClick = {})
        }
    }
}

@Preview(name = "Load error dialog", widthDp = 320, heightDp = 240)
@Composable
private fun LoadErrorDialogPreview() = SaaTheme {
    Box(Modifier.fillMaxWidth().height(240.dp).background(MaterialTheme.colorScheme.background)) {
        LoadErrorDialog(onClose = {}, onRetry = {})
    }
}
