package com.thanhdnv.saa.ui.home

import com.thanhdnv.saa.awards.AwardRecord
import com.thanhdnv.saa.event.EventRecord
import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.home.CountdownCalculator
import com.thanhdnv.saa.home.EventDateFormatter
import com.thanhdnv.saa.home.HomeState
import com.thanhdnv.saa.home.dataOrNull
import com.thanhdnv.saa.home.isRefreshing
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.home.components.AwardCardUi
import com.thanhdnv.saa.ui.home.components.AwardsBlockUi
import com.thanhdnv.saa.ui.home.components.EventBlockUi
import com.thanhdnv.saa.ui.home.components.HomeContentUi
import java.time.Instant

/**
 * Turns the Home data state into what the screen draws, in [AppLanguage]. Pure, so every branch is a JVM test.
 *
 * Per block: no data yet -> spinner; data on hand (loaded, refreshing, or stale behind a failure or a rejected
 * session) -> content; a failure without data -> blank, with the reload hint only once the popup was closed.
 * "Coming soon" hides only when the countdown has reached the event start.
 */
object HomeUiMapper {
    fun toUi(
        state: HomeState,
        now: Instant,
        language: AppLanguage,
        resolveImage: (imageKey: String) -> Int,
    ): HomeContentUi {
        val startReached = state.event.dataOrNull()?.let { CountdownCalculator.remaining(now, it.startTime).reached }
        return HomeContentUi(
            showComingSoon = startReached != true,
            event = state.event.toBlock(EventBlockUi.Loading, { EventBlockUi.Blank(it) }) {
                eventContent(it, now, language)
            },
            awards = state.awards.toBlock(AwardsBlockUi.Loading, { AwardsBlockUi.Blank(it) }) {
                awardsContent(it, language, resolveImage)
            },
            isRefreshing = state.event.isRefreshing || state.awards.isRefreshing,
        )
    }

    /**
     * One "Thời gian: …" / "Địa điểm: …" line. Without a value (the Blank state) the line is empty, label included
     * (spec E08-E10 "dòng để trống"); the row keeps its height, so the layout does not jump when data arrives.
     */
    internal inline fun infoLine(value: String, withLabel: (value: String) -> String): String =
        if (value.isEmpty()) "" else withLabel(value)

    private fun eventContent(event: EventRecord, now: Instant, language: AppLanguage): EventBlockUi.Content {
        val countdown = CountdownCalculator.remaining(now, event.startTime)
        return EventBlockUi.Content(
            days = countdown.days,
            hours = countdown.hours,
            minutes = countdown.minutes,
            dateText = EventDateFormatter.format(event.startTime, language),
            venueText = event.venue.pick(language),
            livestreamText = event.livestreamNote.pick(language),
        )
    }

    private fun awardsContent(awards: List<AwardRecord>, language: AppLanguage, resolveImage: (String) -> Int) =
        if (awards.isEmpty()) {
            AwardsBlockUi.NoAwards
        } else {
            AwardsBlockUi.Content(
                awards.zip(uniqueKeys(awards.map { it.imageKey })) { award, key ->
                    AwardCardUi(
                        key = key,
                        imageRes = resolveImage(award.imageKey),
                        name = award.name.pick(language),
                        description = award.description.pick(language),
                    )
                },
            )
        }

    /** The card list keys its items by these and `image_key` is not unique in the table: repeats get "#2", "#3"... */
    private fun uniqueKeys(imageKeys: List<String>): List<String> {
        val used = HashSet<String>()
        return imageKeys.map { base ->
            generateSequence(1) { it + 1 }.map { n -> if (n == 1) base else "$base#$n" }.first(used::add)
        }
    }

    private fun <T : Any, R> BlockState<T>.toBlock(
        spinner: R,
        blank: (showReloadHint: Boolean) -> R,
        content: (T) -> R,
    ): R = when (this) {
        BlockState.Idle, BlockState.Loading -> spinner
        BlockState.Dismissed -> blank(true)
        is BlockState.Loaded, is BlockState.Failed, is BlockState.SessionRejected ->
            dataOrNull()?.let(content) ?: blank(false)
    }
}
