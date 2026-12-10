package com.thanhdnv.saa.ui.kudos

import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.home.dataOrNull
import com.thanhdnv.saa.kudos.FilterOptions
import com.thanhdnv.saa.kudos.HighlightPaging
import com.thanhdnv.saa.kudos.KudosState
import com.thanhdnv.saa.kudos.KudosStatsData
import com.thanhdnv.saa.kudos.KudosTimeFormatter
import com.thanhdnv.saa.kudos.SpotlightData
import com.thanhdnv.saa.kudos.SpotlightLayout
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.kudos.components.HighlightUi
import com.thanhdnv.saa.ui.kudos.components.KudosBlockUi
import com.thanhdnv.saa.ui.kudos.components.KudosFilterOptionUi
import com.thanhdnv.saa.ui.kudos.components.KudosFiltersUi
import com.thanhdnv.saa.ui.kudos.components.KudosGiftUi
import com.thanhdnv.saa.ui.kudos.components.KudosScreenUi
import com.thanhdnv.saa.ui.kudos.components.KudosStatsUi
import com.thanhdnv.saa.ui.kudos.components.SpotlightLatestUi
import com.thanhdnv.saa.ui.kudos.components.SpotlightNameUi
import com.thanhdnv.saa.ui.kudos.components.SpotlightUi
import java.time.ZoneId

/**
 * Turns the Kudos tab state into what the screen draws, in [AppLanguage] and the device [ZoneId]. Pure, so every branch
 * is a JVM test (cards: [KudosCardUiMapper]).
 *
 * Each block on its own (F005 SM-001): no data yet -> spinner; data on hand (loaded, refreshing, or stale behind a
 * failure or a rejected session) -> content; a failure without data -> blank, with the reload hint only once the popup
 * was closed. The carousel page stays within the cards on screen. Menus list hashtags as "#name" (design V5GRjAdJyb)
 * and departments by code, and have no rows until their options load. Spotlight names sit where [SpotlightLayout] puts
 * them for the receivers and [layoutSeed], so a heart or a language change never moves one. Gift names follow the
 * language with the VN fallback; the "x2" badge shows on a special day.
 */
object KudosUiMapper {
    fun toUi(state: KudosState, language: AppLanguage, zone: ZoneId, layoutSeed: Int): KudosScreenUi = KudosScreenUi(
        highlight = state.highlight.toBlockUi { records ->
            HighlightUi(
                cards = records.map { KudosCardUiMapper.card(it, state.hearts, zone) },
                page = HighlightPaging.clamp(state.highlightPage, records.size),
            )
        },
        spotlight = state.spotlight.toBlockUi { spotlight(it, zone, layoutSeed) },
        stats = state.stats.toBlockUi { stats(it, language) },
        allKudos = state.allKudos.toBlockUi { records -> records.map { KudosCardUiMapper.card(it, state.hearts, zone) } },
        filters = filters(state),
        isRefreshing = state.isRefreshing,
    )

    private inline fun <T : Any, R> BlockState<T>.toBlockUi(content: (T) -> R): KudosBlockUi<R> = when (this) {
        BlockState.Idle, BlockState.Loading -> KudosBlockUi.Loading
        BlockState.Dismissed -> KudosBlockUi.Blank(showReloadHint = true)
        is BlockState.Loaded, is BlockState.Failed, is BlockState.SessionRejected ->
            dataOrNull()?.let { KudosBlockUi.Content(content(it)) } ?: KudosBlockUi.Blank(showReloadHint = false)
    }

    private fun spotlight(data: SpotlightData, zone: ZoneId, layoutSeed: Int): SpotlightUi {
        val names = data.receivers.associate { it.id to it.name }
        return SpotlightUi(
            total = data.total,
            names = SpotlightLayout.layout(data.receivers, layoutSeed).map {
                SpotlightNameUi(it.id, names.getValue(it.id), it.xFraction, it.yFraction)
            },
            latest = data.latest?.let { SpotlightLatestUi(KudosTimeFormatter.spotlight(it.createdAt, zone), it.receiverName) },
        )
    }

    private fun stats(data: KudosStatsData, language: AppLanguage): KudosStatsUi = with(data.stats) {
        KudosStatsUi(
            kudosReceived = kudosReceived,
            kudosSent = kudosSent,
            heartsReceived = heartsReceived,
            showDoubleBadge = isSpecialDay,
            boxesOpened = boxesOpened,
            boxesUnopened = boxesUnopened,
            // The seeded gift name is the whole line ("Nhận được 1 áo phông SAA"): shown as it is, no prefix.
            gifts = data.gifts.map {
                KudosGiftUi(KudosCardUiMapper.initials(it.sunnerName), it.sunnerName, it.giftName.pick(language))
            },
        )
    }

    private fun filters(state: KudosState): KudosFiltersUi {
        val options: FilterOptions? = state.filterOptions.dataOrNull()
        return KudosFiltersUi(
            hashtags = options?.hashtags.orEmpty().map { KudosFilterOptionUi(it.id, "#${it.name}") },
            departments = options?.departments.orEmpty().map { KudosFilterOptionUi(it, it) },
            selectedHashtagId = state.filter.hashtagId,
            selectedDepartment = state.filter.department,
        )
    }
}
