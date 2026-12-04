package com.thanhdnv.saa.ui.home

import com.thanhdnv.saa.awards.AwardPrize
import com.thanhdnv.saa.awards.AwardRecord
import com.thanhdnv.saa.content.LocalizedText
import com.thanhdnv.saa.event.EventRecord
import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.home.HomeState
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.home.components.AwardCardUi
import com.thanhdnv.saa.ui.home.components.AwardsBlockUi
import com.thanhdnv.saa.ui.home.components.EventBlockUi
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every [BlockState] branch of both blocks, the three languages with VN fallback, Coming soon and refreshing. */
class HomeUiMapperTest {
    private fun map(
        event: BlockState<EventRecord> = BlockState.Loaded(sampleEvent),
        awards: BlockState<List<AwardRecord>> = BlockState.Loaded(sampleAwards),
        now: Instant = NOW,
        language: AppLanguage = AppLanguage.VN,
    ) = HomeUiMapper.toUi(HomeState(event, awards), now, language) { key -> IMAGES[key] ?: GENERIC_IMAGE }

    @Test
    fun idleAndLoadingShowSpinnersWithComingSoon() {
        for (state in listOf(BlockState.Idle, BlockState.Loading)) {
            val ui = map(event = state, awards = state)

            assertEquals(EventBlockUi.Loading, ui.event)
            assertEquals(AwardsBlockUi.Loading, ui.awards)
            assertTrue(ui.showComingSoon)
            assertFalse(ui.isRefreshing)
        }
    }

    @Test
    fun loadedEventShowsCountdownDateVenueAndLivestreamInVietnamese() {
        val ui = map()

        assertEquals(
            EventBlockUi.Content("24", "03", "15", "26/12/2026", "Âu Cơ Art Center", "Tường thuật trực tiếp"),
            ui.event,
        )
        assertTrue(ui.showComingSoon)
    }

    @Test
    fun englishAndJapanesePickTheirTextsAndFallBackToVietnamese() {
        val english = map(language = AppLanguage.EN).event as EventBlockUi.Content
        assertEquals("Dec 26, 2026", english.dateText)
        assertEquals("Au Co Art Center", english.venueText)
        assertEquals("Tường thuật trực tiếp", english.livestreamText) // EN missing -> VN

        val japanese = map(language = AppLanguage.JA).event as EventBlockUi.Content
        assertEquals("2026年12月26日", japanese.dateText)
        assertEquals("Âu Cơ Art Center", japanese.venueText) // JA blank -> VN
        assertEquals("ライブ配信", japanese.livestreamText)
    }

    @Test
    fun countdownAtTheStartShowsZerosAndHidesComingSoon() {
        val ui = map(now = START.plusSeconds(86_400))

        val content = ui.event as EventBlockUi.Content
        assertEquals(listOf("00", "00", "00"), listOf(content.days, content.hours, content.minutes))
        assertFalse(ui.showComingSoon)
    }

    @Test
    fun underAMinuteLeftShowsZerosButKeepsComingSoon() {
        val ui = map(now = START.minusSeconds(30))

        val content = ui.event as EventBlockUi.Content
        assertEquals(listOf("00", "00", "00"), listOf(content.days, content.hours, content.minutes))
        assertTrue(ui.showComingSoon)
    }

    @Test
    fun failedOrRejectedBlocksKeepStaleDataOrShowBlankWithoutHint() {
        val stale = map(event = BlockState.Failed(sampleEvent), awards = BlockState.SessionRejected(sampleAwards))
        assertEquals("24", (stale.event as EventBlockUi.Content).days)
        assertEquals(2, (stale.awards as AwardsBlockUi.Content).cards.size)

        val empty = map(event = BlockState.SessionRejected(null), awards = BlockState.Failed(null))
        assertEquals(EventBlockUi.Blank(showReloadHint = false), empty.event)
        assertEquals(AwardsBlockUi.Blank(showReloadHint = false), empty.awards)
        assertTrue(empty.showComingSoon)
    }

    @Test
    fun infoLineIsEmptyWithoutAValueSoTheBlankStateShowsNoLabelText() {
        assertEquals("", HomeUiMapper.infoLine("") { "Thời gian: $it" })
        assertEquals("Địa điểm: Âu Cơ", HomeUiMapper.infoLine("Âu Cơ") { "Địa điểm: $it" })
    }

    @Test
    fun dismissedBlocksShowBlankWithTheReloadHint() {
        val ui = map(event = BlockState.Dismissed, awards = BlockState.Dismissed)

        assertEquals(EventBlockUi.Blank(showReloadHint = true), ui.event)
        assertEquals(AwardsBlockUi.Blank(showReloadHint = true), ui.awards)
        assertTrue(ui.showComingSoon)
    }

    @Test
    fun staleEventPastTheStartStillHidesComingSoon() {
        val ui = map(event = BlockState.Failed(sampleEvent), now = START)

        assertFalse(ui.showComingSoon)
    }

    @Test
    fun emptyAwardListShowsNoAwardsLoadedOrStale() {
        assertEquals(AwardsBlockUi.NoAwards, map(awards = BlockState.Loaded(emptyList())).awards)
        assertEquals(AwardsBlockUi.NoAwards, map(awards = BlockState.Failed(emptyList())).awards)
    }

    @Test
    fun awardCardsResolveImagesAndPickTextsPerLanguage() {
        val vietnamese = map().awards as AwardsBlockUi.Content
        assertEquals(
            listOf(
                AwardCardUi("award-1", TOP_TALENT_IMAGE, "Top Talent", "Mô tả Top Talent"),
                AwardCardUi("award-2", GENERIC_IMAGE, "Giải cũ", "Mô tả giải cũ"),
            ),
            vietnamese.cards,
        )

        val english = map(language = AppLanguage.EN).awards as AwardsBlockUi.Content
        assertEquals("Top Talent award", english.cards[0].description)
        assertEquals("Giải cũ", english.cards[1].name) // EN missing -> VN
    }

    @Test
    fun cardKeyIsTheAwardIdSoAwardsSharingAnImageKeepDistinctKeys() {
        val twins = listOf(
            sampleAwards[0].copy(id = "a"),
            sampleAwards[0].copy(id = "b"),
            sampleAwards[0].copy(id = "c"),
        )

        val keys = (map(awards = BlockState.Loaded(twins)).awards as AwardsBlockUi.Content).cards.map { it.key }

        assertEquals(listOf("a", "b", "c"), keys)
    }

    @Test
    fun descriptionRunsOfNewlinesBecomeOneSpaceInEveryLanguage() {
        val award = sampleAwards[0].copy(
            description = LocalizedText("a\n\nb\nc\n\n\nd", "e\n\nf", "g\nh"),
        )

        fun description(language: AppLanguage) =
            (map(awards = BlockState.Loaded(listOf(award)), language = language).awards as AwardsBlockUi.Content)
                .cards.single().description

        assertEquals("a b c d", description(AppLanguage.VN))
        assertEquals("e f", description(AppLanguage.EN))
        assertEquals("g h", description(AppLanguage.JA))
    }

    @Test
    fun descriptionCrLfAndSpacePaddedNewlinesCollapseToOneSpaceAndTrim() {
        val award = sampleAwards[0].copy(description = LocalizedText("a \r\n b\n", "c  \n\r\n  d", "\ne"))

        fun description(language: AppLanguage) =
            (map(awards = BlockState.Loaded(listOf(award)), language = language).awards as AwardsBlockUi.Content)
                .cards.single().description

        assertEquals("a b", description(AppLanguage.VN))
        assertEquals("c d", description(AppLanguage.EN))
        assertEquals("e", description(AppLanguage.JA))
    }

    @Test
    fun anyBlockRefreshingShowsTheRefreshIndicator() {
        assertTrue(map(event = BlockState.Loaded(sampleEvent, refreshing = true)).isRefreshing)
        assertTrue(map(awards = BlockState.Loaded(sampleAwards, refreshing = true)).isRefreshing)
        assertFalse(map(event = BlockState.Failed(sampleEvent), awards = BlockState.Loading).isRefreshing)
    }

    private companion object {
        val START: Instant = Instant.parse("2026-12-25T17:00:00Z") // 26/12/2026 00:00 UTC+7
        val NOW: Instant = Instant.parse("2026-12-01T13:45:00Z") // 24 d 3 h 15 m before START

        const val TOP_TALENT_IMAGE = 11
        const val GENERIC_IMAGE = 99
        val IMAGES = mapOf("top_talent" to TOP_TALENT_IMAGE)

        val sampleEvent = EventRecord(
            startTime = START,
            venue = LocalizedText("Âu Cơ Art Center", "Au Co Art Center", " "),
            livestreamNote = LocalizedText("Tường thuật trực tiếp", null, "ライブ配信"),
        )

        val sampleAwards = listOf(
            AwardRecord(
                id = "award-1",
                imageKey = "top_talent",
                name = LocalizedText("Top Talent", "Top Talent", "トップタレント"),
                description = LocalizedText("Mô tả Top Talent", "Top Talent award", null),
                quantity = 10,
                quantityUnit = LocalizedText("Cá nhân", null, null),
                prizes = listOf(AwardPrize(7_000_000L, LocalizedText("cho giải cá nhân", null, null))),
            ),
            AwardRecord(
                id = "award-2",
                imageKey = "retired_award",
                name = LocalizedText("Giải cũ", null, null),
                description = LocalizedText("Mô tả giải cũ", null, null),
                quantity = 1,
                quantityUnit = LocalizedText("Tập thể", null, null),
                prizes = emptyList(),
            ),
        )
    }
}
