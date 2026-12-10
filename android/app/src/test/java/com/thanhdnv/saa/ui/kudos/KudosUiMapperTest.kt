package com.thanhdnv.saa.ui.kudos

import com.thanhdnv.saa.content.LocalizedText
import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.kudos.HeartEntry
import com.thanhdnv.saa.kudos.KudosFilter
import com.thanhdnv.saa.kudos.KudosState
import com.thanhdnv.saa.kudos.RecentGift
import com.thanhdnv.saa.kudos.SpotlightLayout
import com.thanhdnv.saa.kudos.SpotlightReceiver
import com.thanhdnv.saa.kudos.sampleFilterOptions
import com.thanhdnv.saa.kudos.sampleKudosRecord
import com.thanhdnv.saa.kudos.sampleKudosStats
import com.thanhdnv.saa.kudos.sampleKudosTime
import com.thanhdnv.saa.kudos.sampleSpotlight
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.kudos.components.HighlightUi
import com.thanhdnv.saa.ui.kudos.components.KudosBlockUi
import com.thanhdnv.saa.ui.kudos.components.KudosFilterOptionUi
import com.thanhdnv.saa.ui.kudos.components.KudosFiltersUi
import com.thanhdnv.saa.ui.kudos.components.KudosGiftUi
import com.thanhdnv.saa.ui.kudos.components.KudosStatsUi
import com.thanhdnv.saa.ui.kudos.components.SpotlightLatestUi
import com.thanhdnv.saa.ui.kudos.components.SpotlightUi
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Kudos tab state as drawn (F005 SM-001, A2-A17; F006 BR-009; F002 SC-010): every block state, filters, page, language. */
class KudosUiMapperTest {
    private val ict = ZoneId.of("Asia/Ho_Chi_Minh")
    private val cards = listOf(sampleKudosRecord(id = "kudos-1"), sampleKudosRecord(id = "kudos-2", heartsCount = 0))

    private fun map(state: KudosState, language: AppLanguage = AppLanguage.VN) =
        KudosUiMapper.toUi(state, language, ict, layoutSeed = SEED)

    private val loaded = KudosState(
        highlight = BlockState.Loaded(cards),
        allKudos = BlockState.Loaded(cards.take(1)),
        spotlight = BlockState.Loaded(sampleSpotlight),
        stats = BlockState.Loaded(sampleKudosStats),
        filterOptions = BlockState.Loaded(sampleFilterOptions),
        highlightPage = 1,
    )

    @Test
    fun `before and during the first load every block shows its spinner and the menus have no rows`() {
        for (state in listOf(KudosState(), KudosState(BlockState.Loading, BlockState.Loading, BlockState.Loading, BlockState.Loading))) {
            val ui = map(state)

            assertEquals(KudosBlockUi.Loading, ui.highlight)
            assertEquals(KudosBlockUi.Loading, ui.spotlight)
            assertEquals(KudosBlockUi.Loading, ui.stats)
            assertEquals(KudosBlockUi.Loading, ui.allKudos)
            assertEquals(KudosFiltersUi(emptyList(), emptyList(), null, null), ui.filters)
            assertFalse(ui.isRefreshing)
        }
    }

    @Test
    fun `loaded blocks show their content through the card mapper`() {
        val ui = map(loaded)

        val expectedCards = cards.map { KudosCardUiMapper.card(it, emptyMap(), ict) }
        assertEquals(KudosBlockUi.Content(HighlightUi(expectedCards, page = 1)), ui.highlight)
        assertEquals(KudosBlockUi.Content(expectedCards.take(1)), ui.allKudos)
    }

    @Test
    fun `a failure keeps the data on screen, blank without data, and the reload hint only after Close`() {
        val stale = map(loaded.copy(highlight = BlockState.Failed(cards), stats = BlockState.SessionRejected(sampleKudosStats)))
        val empty = map(loaded.copy(highlight = BlockState.Failed(null), stats = BlockState.SessionRejected(null)))
        val closed = map(loaded.copy(highlight = BlockState.Dismissed, spotlight = BlockState.Dismissed))

        assertTrue(stale.highlight is KudosBlockUi.Content && stale.stats is KudosBlockUi.Content)
        assertEquals(KudosBlockUi.Blank(showReloadHint = false), empty.highlight)
        assertEquals(KudosBlockUi.Blank(showReloadHint = false), empty.stats)
        assertEquals(KudosBlockUi.Blank(showReloadHint = true), closed.highlight)
        assertEquals(KudosBlockUi.Blank(showReloadHint = true), closed.spotlight)
    }

    @Test
    fun `the carousel page is kept within the cards on screen, page 0 when there is none`() {
        val past = map(loaded.copy(highlightPage = 7)).highlight as KudosBlockUi.Content
        val none = map(loaded.copy(highlight = BlockState.Loaded(emptyList()), highlightPage = 3)).highlight

        assertEquals(1, past.value.page)
        assertEquals(KudosBlockUi.Content(HighlightUi(emptyList(), page = 0)), none)
    }

    @Test
    fun `hearts come from the shared entries in both lists`() {
        val entry = HeartEntry(count = 9, hearted = true, pending = true)
        val ui = map(loaded.copy(allKudos = BlockState.Loaded(cards), hearts = mapOf("kudos-2" to entry)))

        val highlight = (ui.highlight as KudosBlockUi.Content).value.cards[1].heart
        val all = (ui.allKudos as KudosBlockUi.Content).value[1].heart
        assertEquals(highlight, all)
        assertEquals(9 to true, highlight.count to highlight.pending)
    }

    @Test
    fun `filters list hashtags as #name and departments by code, with the selection, and keep it while options load`() {
        val filter = KudosFilter(hashtagId = "hashtag-1", department = "CEVC1")

        val ui = map(loaded.copy(filter = filter))
        val loading = map(loaded.copy(filter = filter, filterOptions = BlockState.Loading))

        val expected = KudosFiltersUi(
            hashtags = listOf(KudosFilterOptionUi("hashtag-1", "#Dedicated")),
            departments = listOf(KudosFilterOptionUi("CECV10", "CECV10"), KudosFilterOptionUi("CEVC1", "CEVC1")),
            selectedHashtagId = "hashtag-1",
            selectedDepartment = "CEVC1",
        )
        assertEquals(expected, ui.filters)
        assertEquals(expected.copy(hashtags = emptyList(), departments = emptyList()), loading.filters)
    }

    @Test
    fun `spotlight shows the total, names at their seeded places and the newest kudos in local time`() {
        val receivers = listOf(SpotlightReceiver("r-2", "Bình"), SpotlightReceiver("r-1", "An"))
        val data = sampleSpotlight.copy(total = 388, receivers = receivers)

        val ui = map(loaded.copy(spotlight = BlockState.Loaded(data))).spotlight as KudosBlockUi.Content
        val noLatest = map(loaded.copy(spotlight = BlockState.Loaded(data.copy(latest = null)))).spotlight

        val names = mapOf("r-1" to "An", "r-2" to "Bình")
        val placed = SpotlightLayout.layout(receivers, SEED).map { names.getValue(it.id) to (it.xFraction to it.yFraction) }
        assertEquals(placed, ui.value.names.map { it.name to (it.xFraction to it.yFraction) })
        assertEquals(388, ui.value.total)
        assertEquals(SpotlightLatestUi("08:30AM", "Trần Thị B"), ui.value.latest)
        assertEquals(null, (noLatest as KudosBlockUi.Content<SpotlightUi>).value.latest)
    }

    @Test
    fun `a heart or a language change never moves a spotlight name`() {
        val before = map(loaded).spotlight

        val after = map(loaded.copy(hearts = mapOf("kudos-1" to HeartEntry(1, true, true))), AppLanguage.JA).spotlight

        assertEquals(before, after)
    }

    @Test
    fun `stats show my numbers, the x2 badge on a special day and gift names in the app language`() {
        val gifts = listOf(RecentGift(sampleKudosTime, "Lê C", LocalizedText("Áo thun", "T-shirt", null)))
        val special = sampleKudosStats.copy(stats = sampleKudosStats.stats.copy(isSpecialDay = true), gifts = gifts)
        val state = loaded.copy(stats = BlockState.Loaded(special))

        fun giftIn(language: AppLanguage) = ((map(state, language).stats as KudosBlockUi.Content).value.gifts.single())

        val vn = map(state).stats as KudosBlockUi.Content
        assertEquals(KudosStatsUi(12, 3, 9, showDoubleBadge = true, boxesOpened = 2, boxesUnopened = 1,
            gifts = listOf(KudosGiftUi("LC", "Lê C", "Áo thun"))), vn.value)
        assertEquals("T-shirt", giftIn(AppLanguage.EN).giftName)
        assertEquals("Áo thun", giftIn(AppLanguage.JA).giftName) // no JA name: falls back to VN
    }

    @Test
    fun `no special day hides the badge and no opened box leaves the gift list empty`() {
        val ui = map(loaded.copy(stats = BlockState.Loaded(sampleKudosStats.copy(gifts = emptyList())))).stats

        val stats = (ui as KudosBlockUi.Content).value
        assertFalse(stats.showDoubleBadge)
        assertEquals(emptyList<KudosGiftUi>(), stats.gifts)
    }

    @Test
    fun `the pull indicator shows while any block reloads behind its data`() {
        assertTrue(map(loaded.copy(stats = BlockState.Loaded(sampleKudosStats, refreshing = true))).isRefreshing)
        assertFalse(map(loaded).isRefreshing)
    }

    private companion object {
        const val SEED = 2025
    }
}
