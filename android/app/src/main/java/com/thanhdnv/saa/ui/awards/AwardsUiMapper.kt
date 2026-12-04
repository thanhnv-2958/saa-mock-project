package com.thanhdnv.saa.ui.awards

import com.thanhdnv.saa.awards.AwardDetailFormatter
import com.thanhdnv.saa.awards.AwardRecord
import com.thanhdnv.saa.awards.AwardsState
import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.home.dataOrNull
import com.thanhdnv.saa.home.isRefreshing
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.awards.components.AwardDetailUi
import com.thanhdnv.saa.ui.awards.components.AwardOptionUi
import com.thanhdnv.saa.ui.awards.components.AwardPrizeUi
import com.thanhdnv.saa.ui.awards.components.AwardsDetailUi
import com.thanhdnv.saa.ui.awards.components.AwardsScreenUi

/**
 * Turns the Awards state into what the screen draws, in [AppLanguage]. Pure, so every branch is a JVM test.
 *
 * No data yet -> spinner; data on hand (loaded, refreshing, or stale behind a failure or a rejected session) -> the
 * menu and the selected award (the selected id if the data holds it, else the first); an empty list -> "Chưa có giải
 * thưởng"; a failure without data -> blank, with the reload hint only once the popup was closed. Each text is picked
 * per field with the VN fallback; descriptions keep their `\n` line breaks.
 */
object AwardsUiMapper {
    fun toUi(state: AwardsState, language: AppLanguage, resolveImage: (imageKey: String) -> Int): AwardsScreenUi {
        val detail = when (val awards = state.awards) {
            BlockState.Idle, BlockState.Loading -> AwardsDetailUi.Loading
            BlockState.Dismissed -> AwardsDetailUi.Blank(showReloadHint = true)
            is BlockState.Loaded, is BlockState.Failed, is BlockState.SessionRejected ->
                awards.dataOrNull()?.let { content(it, state, language, resolveImage) }
                    ?: AwardsDetailUi.Blank(showReloadHint = false)
        }
        return AwardsScreenUi(detail, isRefreshing = state.awards.isRefreshing)
    }

    private fun content(
        awards: List<AwardRecord>,
        state: AwardsState,
        language: AppLanguage,
        resolveImage: (String) -> Int,
    ): AwardsDetailUi {
        val selectedId = state.selection.effectiveId(awards.map(AwardRecord::id)) ?: return AwardsDetailUi.NoAwards
        val selected = awards.first { it.id == selectedId }
        return AwardsDetailUi.Content(
            options = awards.map { AwardOptionUi(it.id, it.name.pick(language)) },
            selected = AwardDetailUi(
                id = selected.id,
                imageRes = resolveImage(selected.imageKey),
                name = selected.name.pick(language),
                description = selected.description.pick(language),
                quantity = AwardDetailFormatter.quantity(selected.quantity),
                quantityUnit = selected.quantityUnit.pick(language),
                prizes = selected.prizes.map {
                    AwardPrizeUi(AwardDetailFormatter.money(it.amountVnd, language), it.note.pick(language))
                },
            ),
        )
    }
}
