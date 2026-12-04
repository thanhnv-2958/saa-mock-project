package com.thanhdnv.saa.awards

/** Where the Awards screen scrolls on its next frame: the page top, or the selected award's image block. */
enum class AwardsScrollTarget { Top, ImageBlock }

/**
 * The selected award on the Awards screen (F004 BR-008). It is an award id, never a name (names follow the display
 * language) nor an `image_key` (it repeats), so a language change cannot move it. [awardId] null means the first award
 * in display order. [pendingScroll] is a one-shot request: the screen scrolls, then calls [scrollHandled].
 * Lives for the session: the owner resets it on sign-out (F001 BR-005).
 */
data class AwardsSelection(val awardId: String? = null, val pendingScroll: AwardsScrollTarget? = null) {
    /** An entry point from Home: ABOUT AWARD (null = first award) or a card's "Chi tiết" (its id). Opens at the top. */
    fun openAt(awardId: String?): AwardsSelection = AwardsSelection(awardId, AwardsScrollTarget.Top)

    /** A menu row: that award, scrolled to its image block, even when it is the award already selected. */
    fun select(awardId: String): AwardsSelection = AwardsSelection(awardId, AwardsScrollTarget.ImageBlock)

    /**
     * Checked against the loaded ids when new data arrives and on `openAt` with data already shown: an id it no
     * longer holds (deleted on refresh, or a stale "Chi tiết" target) falls back to the first award from the top.
     * A present id, or the default selection, stays as it is.
     */
    fun reconciled(awardIds: List<String>): AwardsSelection =
        if (awardId == null || awardId in awardIds) this else AwardsSelection(null, AwardsScrollTarget.Top)

    /** The award to show from [awardIds] (display order): the selected one if present, else the first, else none. */
    fun effectiveId(awardIds: List<String>): String? = awardId?.takeIf { it in awardIds } ?: awardIds.firstOrNull()

    fun scrollHandled(): AwardsSelection = copy(pendingScroll = null)
}
