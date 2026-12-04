package com.thanhdnv.saa.ui.awards.components

import androidx.annotation.DrawableRes

/** The selector + detail area. Header, KUDOS banner, eyebrow/title and the Kudos block are drawn outside it, always. */
sealed interface AwardsDetailUi {
    /** Spinner; selector and detail hidden. */
    data object Loading : AwardsDetailUi

    /** Failed, no data: nothing in the area; [showReloadHint] only after the error popup was closed. */
    data class Blank(val showReloadHint: Boolean) : AwardsDetailUi

    /** "Chưa có giải thưởng". */
    data object NoAwards : AwardsDetailUi

    data class Content(val options: List<AwardOptionUi>, val selected: AwardDetailUi) : AwardsDetailUi
}

/** Menu row, in sort order; [name] is already language-picked. */
data class AwardOptionUi(val id: String, val name: String)

data class AwardDetailUi(
    val id: String,
    @DrawableRes val imageRes: Int,
    val name: String,
    val description: String,      // may hold "\n" (line break) and "\n\n" (blank line): rendered as is
    val quantity: String,         // pre-formatted, at least 2 digits: "01", "10"
    val quantityUnit: String,     // language-picked: "Cá nhân"
    val prizes: List<AwardPrizeUi>, // 0..n in sort order; empty hides the whole "Giá trị giải thưởng" block
)

/** Both texts pre-formatted: "15.000.000 VNĐ" / "cho giải cá nhân". */
data class AwardPrizeUi(val amount: String, val note: String)

/** Mapper output (phase 07). */
data class AwardsScreenUi(val detail: AwardsDetailUi, val isRefreshing: Boolean)
