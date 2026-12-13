package com.thanhdnv.saa.ui.kudos.components

/**
 * The card area of All Kudos. Reuses [KudosBlockUi]: Loading = first-page spinner; Blank(showReloadHint) = first page failed, the hint
 * "Kéo xuống để tải lại" shows only after the error popup was closed; Content = the cards (an empty list shows "Hiện tại chưa có Kudos nào.").
 */
data class AllKudosPageUi(
    val cards: List<KudosCardUi>, // newest first; the list is keyed by KudosCardUi.id
    val loadingMore: Boolean,     // small spinner after the last card; false at the end and after a failed page
)

data class AllKudosScreenUi(
    val list: KudosBlockUi<AllKudosPageUi>,
    val isRefreshing: Boolean, // pull-to-refresh indicator, the cards stay
)

/**
 * Every callback of the screen. Hashtag, sender and receiver go to [onComingSoon] (card body and "Xem chi tiết" to [onOpenKudoDetail]): a hashtag on an
 * All Kudos card never reaches a filter.
 */
data class AllKudosActions(
    val onBack: () -> Unit,                    // top-bar back
    val onRefresh: () -> Unit,                 // pull at the top of the list
    val onHeartTap: (kudosId: String) -> Unit, // only fired when heart.enabled && !heart.pending (KudosCard rule)
    val onCopyLink: (kudosId: String) -> Unit,
    val onComingSoon: () -> Unit,
    val onOpenKudoDetail: (kudosId: String) -> Unit, // card body + "Xem chi tiết"
)
