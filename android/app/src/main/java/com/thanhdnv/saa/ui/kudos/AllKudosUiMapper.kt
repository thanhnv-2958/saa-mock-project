package com.thanhdnv.saa.ui.kudos

import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.home.dataOrNull
import com.thanhdnv.saa.home.isRefreshing
import com.thanhdnv.saa.kudos.AllKudosTail
import com.thanhdnv.saa.kudos.KudosRecord
import com.thanhdnv.saa.kudos.KudosState
import com.thanhdnv.saa.ui.kudos.components.AllKudosPageUi
import com.thanhdnv.saa.ui.kudos.components.AllKudosScreenUi
import com.thanhdnv.saa.ui.kudos.components.KudosBlockUi
import java.time.ZoneId

/**
 * The All Kudos list as drawn (F005 A21, DEC-004), from [KudosState.allKudosList] (SM-001) and its tail (SM-003) only:
 * the tab's blocks, filter and refresh never reach it (BR-012). Pure, so every DEC-004 row is a JVM test.
 *
 * No cards yet -> spinner; cards on hand (loaded, refreshing, or kept behind a failed pull or a rejected session) ->
 * the cards, with the small spinner after the last one while the next page loads; a failed first page -> blank, with
 * the reload hint only once the popup was closed. Cards go through [KudosCardUiMapper] with the hearts shared with the
 * Kudos tab (FR-277), times in the device [ZoneId]. Nothing here depends on the language: the titles are English and
 * the card text is never translated.
 */
internal object AllKudosUiMapper {
    fun toUi(state: KudosState, zone: ZoneId): AllKudosScreenUi {
        val list = state.allKudosList
        val shown = when (list) {
            BlockState.Idle, BlockState.Loading -> KudosBlockUi.Loading
            BlockState.Dismissed -> KudosBlockUi.Blank(showReloadHint = true)
            is BlockState.Loaded, is BlockState.Failed, is BlockState.SessionRejected ->
                list.dataOrNull()?.let { KudosBlockUi.Content(page(it, state, zone)) }
                    ?: KudosBlockUi.Blank(showReloadHint = false)
        }
        return AllKudosScreenUi(list = shown, isRefreshing = list.isRefreshing)
    }

    private fun page(records: List<KudosRecord>, state: KudosState, zone: ZoneId) = AllKudosPageUi(
        cards = records.map { KudosCardUiMapper.card(it, state.hearts, zone) },
        loadingMore = state.allKudosTail == AllKudosTail.LoadingMore,
    )
}
