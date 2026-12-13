package com.thanhdnv.saa.ui.kudos

import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.home.dataOrNull
import com.thanhdnv.saa.home.isRefreshing
import com.thanhdnv.saa.kudos.KudoDetailLookup
import com.thanhdnv.saa.kudos.KudosState
import com.thanhdnv.saa.ui.kudos.components.KudoDetailCardUi
import com.thanhdnv.saa.ui.kudos.components.KudoDetailScreenUi
import com.thanhdnv.saa.ui.kudos.components.KudoImageUi
import com.thanhdnv.saa.ui.kudos.components.KudosBlockUi
import java.time.ZoneId

/**
 * The Kudo detail as drawn (F005 A24, DEC-006), from [KudosState.kudoDetail] (SM-004) only: the tab's blocks, the filter and
 * All Kudos never reach it, and only a Kudos with the [toUi] `requestedId` is ever drawn. Pure, so every DEC-006 row is a JVM test.
 *
 * No answer yet -> spinner; a Kudos on hand (loaded, refreshing, or kept behind a failed pull or a rejected session) -> the
 * card, which goes through [KudosCardUiMapper] with the hearts shared with the tab and All Kudos (FR-286), its time in the
 * device [ZoneId] and its images by position; a Kudos that is gone -> content with no card (the not-found text); a failed
 * read with nothing to show -> blank, with the reload hint only once the popup was closed.
 */
internal object KudoDetailUiMapper {
    fun toUi(state: KudosState, zone: ZoneId, requestedId: String): KudoDetailScreenUi {
        val lookup = state.kudoDetail
        val shown = when (lookup) {
            BlockState.Idle, BlockState.Loading -> KudosBlockUi.Loading
            BlockState.Dismissed -> KudosBlockUi.Blank(showReloadHint = true)
            is BlockState.Loaded, is BlockState.Failed, is BlockState.SessionRejected ->
                when (val data = lookup.dataOrNull()) {
                    // A card of another Kudos (a stale block, a restored screen) is never shown under this id.
                    is KudoDetailLookup.Found ->
                        if (data.detail.record.id == requestedId) KudosBlockUi.Content(card(data, state, zone)) else KudosBlockUi.Loading
                    KudoDetailLookup.NotFound -> KudosBlockUi.Content(null)
                    null -> KudosBlockUi.Blank(showReloadHint = false)
                }
        }
        return KudoDetailScreenUi(content = shown, isRefreshing = lookup.isRefreshing && shown != KudosBlockUi.Loading)
    }

    private fun card(found: KudoDetailLookup.Found, state: KudosState, zone: ZoneId) = KudoDetailCardUi(
        card = KudosCardUiMapper.card(found.detail.record, state.hearts, zone),
        images = found.detail.images.sortedBy { it.position }.map { KudoImageUi(it.storagePath) },
    )
}
