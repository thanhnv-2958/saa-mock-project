package com.thanhdnv.saa.ui.kudos.components

/** One independently loaded block (Highlight, Spotlight, stats + gifts, All Kudos). Drawn inside the block's own area. */
sealed interface KudosBlockUi<out T> {
    data object Loading : KudosBlockUi<Nothing>                           // spinner in the block area

    /** Failed, no data; the hint "Kéo xuống để tải lại" shows only after the error popup was closed. */
    data class Blank(val showReloadHint: Boolean) : KudosBlockUi<Nothing>

    data class Content<T>(val value: T) : KudosBlockUi<T>
}

data class KudosPersonUi(
    val initials: String,
    val name: String,
    val departmentCode: String,
    val stars: Int, // 0..3
    val titleBadge: String?, // null = no chip
    val isAnonymous: Boolean = false, // anonymous sender (FR-290): incognito avatar + "Người gửi ẩn danh"; name = the sender's chosen alias
)

data class KudosHeartUi(
    val count: Int,
    val hearted: Boolean,
    val pending: Boolean, // small spinner on the button
    val enabled: Boolean, // false = sent by me: grey, tap does nothing
)

data class KudosHashtagUi(val id: String, val name: String) // name without "#"; the UI draws "#name"

data class KudosCardUi(
    val id: String,
    val sender: KudosPersonUi,
    val receiver: KudosPersonUi,
    val time: String, // pre-formatted "HH:mm - MM/DD/YYYY"
    val title: String?,
    val content: String,
    val hashtags: List<KudosHashtagUi>,
    val heart: KudosHeartUi,
)

data class HighlightUi(val cards: List<KudosCardUi>, val page: Int) // cards 0..5; empty -> "Hiện tại chưa có Kudos nào."; page 0-based

data class SpotlightNameUi(val id: String, val name: String, val xFraction: Float, val yFraction: Float) // 0..1 of board size

data class SpotlightLatestUi(val time: String, val receiverName: String) // time pre-formatted "08:30PM"

/** px; already clamped by the caller. Scale origin = board centre, translation applied after scaling. */
data class SpotlightTransformUi(val scale: Float, val offsetX: Float, val offsetY: Float)

data class SpotlightUi(val total: Int, val names: List<SpotlightNameUi>, val latest: SpotlightLatestUi?) // null latest hides the line

data class KudosGiftUi(val initials: String, val sunnerName: String, val giftName: String) // giftName already language-picked

data class KudosStatsUi(
    val kudosReceived: Int,
    val kudosSent: Int,
    val heartsReceived: Int,
    val showDoubleBadge: Boolean,
    val boxesOpened: Int,
    val boxesUnopened: Int,
    val gifts: List<KudosGiftUi>, // 0..10; empty -> "Chưa có dữ liệu"
)

data class KudosFilterOptionUi(val value: String, val label: String) // hashtag id or department code

/** Options are empty while loading / failed: the menu then shows no rows. */
data class KudosFiltersUi(
    val hashtags: List<KudosFilterOptionUi>,
    val departments: List<KudosFilterOptionUi>,
    val selectedHashtagId: String?,
    val selectedDepartment: String?,
)

data class KudosScreenUi(
    val highlight: KudosBlockUi<HighlightUi>,
    val spotlight: KudosBlockUi<SpotlightUi>,
    val stats: KudosBlockUi<KudosStatsUi>,
    val allKudos: KudosBlockUi<List<KudosCardUi>>,
    val filters: KudosFiltersUi,
    val isRefreshing: Boolean,
)

/** All callbacks of the body, grouped so call sites stay short. */
data class KudosBodyActions(
    val onHighlightPageChanged: (page: Int) -> Unit,    // pager settled on a page (swipe or prev/next)
    val onHashtagSelected: (hashtagId: String) -> Unit, // dropdown row (also the selected one: caller clears)
    val onDepartmentSelected: (code: String) -> Unit,   // dropdown row (same rule)
    val onCardHashtagTap: (hashtagId: String) -> Unit,  // chip on a card (selected one: caller keeps)
    val onHeartTap: (kudosId: String) -> Unit,          // only fired when heart.enabled && !heart.pending
    val onCopyLink: (kudosId: String) -> Unit,
    val onSpotlightTransform: (zoomChange: Float, panX: Float, panY: Float, boardWidthPx: Int, boardHeightPx: Int) -> Unit,
    val onSpotlightDoubleTap: () -> Unit,
    val onComingSoon: () -> Unit, // sender/receiver, Spotlight search, "Mở quà"
    val onViewAllKudos: () -> Unit, // "View all Kudos": opens the All Kudos screen
    val onOpenKudoDetail: (kudosId: String) -> Unit, // card body + "Xem chi tiết"
    val onOpenWriteKudo: () -> Unit, // send field (FR-116)
)

/** The card-level callbacks of [KudosBodyActions], handed to every card of Highlight and All Kudos. */
internal data class KudosCardActions(
    val onHashtagTap: (hashtagId: String) -> Unit,
    val onHeartTap: (kudosId: String) -> Unit,
    val onCopyLink: (kudosId: String) -> Unit,
    val onComingSoon: () -> Unit,
    val onOpenDetail: (kudosId: String) -> Unit, // card body + "Xem chi tiết"
)

internal fun KudosBodyActions.cardActions() = KudosCardActions(onCardHashtagTap, onHeartTap, onCopyLink, onComingSoon, onOpenKudoDetail)
