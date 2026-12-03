package com.thanhdnv.saa.ui.home.components

import androidx.annotation.DrawableRes

/** Countdown tiles + the 3 info lines. The "ROOT FURTHER" logo and "Coming soon" sit outside this block. */
sealed interface EventBlockUi {
    /** Spinner replaces tiles + lines (no data yet). */
    data object Loading : EventBlockUi

    /** Tiles show "--", lines are empty; [showReloadHint] only after the error popup was closed. */
    data class Blank(val showReloadHint: Boolean) : EventBlockUi

    data class Content(
        val days: String, val hours: String, val minutes: String, // pre-padded: "24" "03" "15"; days may be "120"
        val dateText: String,                                     // already formatted per language, UTC+7
        val venueText: String, val livestreamText: String,        // already language-picked (VN fallback)
    ) : EventBlockUi
}

/** The awards header ("Sun* Annual Awards 2025" / title) is always drawn. */
sealed interface AwardsBlockUi {
    data object Loading : AwardsBlockUi
    data class Blank(val showReloadHint: Boolean) : AwardsBlockUi
    data object NoAwards : AwardsBlockUi // inline "Chưa có giải thưởng"
    data class Content(val cards: List<AwardCardUi>) : AwardsBlockUi
}

data class AwardCardUi(val key: String, @DrawableRes val imageRes: Int, val name: String, val description: String)

data class HomeContentUi(
    val showComingSoon: Boolean, // false only once the countdown reached zero
    val event: EventBlockUi,
    val awards: AwardsBlockUi,
    val isRefreshing: Boolean,   // pull-to-refresh indicator; content stays
)

enum class HomeTapTarget { AboutAward, AboutKudos, KudosDetail, FabPen, FabKudos }

enum class BottomTab { Saa2025, Awards, Kudos, Profile }
