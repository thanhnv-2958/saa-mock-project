package com.thanhdnv.saa.ui.kudos

import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.kudos.AllKudosTail
import com.thanhdnv.saa.kudos.HeartEntry
import com.thanhdnv.saa.kudos.KudosFilter
import com.thanhdnv.saa.kudos.KudosRecord
import com.thanhdnv.saa.kudos.KudosState
import com.thanhdnv.saa.kudos.sampleKudosRecord
import com.thanhdnv.saa.ui.kudos.components.AllKudosPageUi
import com.thanhdnv.saa.ui.kudos.components.AllKudosScreenUi
import com.thanhdnv.saa.ui.kudos.components.KudosBlockUi
import com.thanhdnv.saa.ui.kudos.components.KudosHeartUi
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The All Kudos list as drawn (F005 DEC-004, SM-001 for the first page, SM-003 for the tail, FR-277 hearts): every row of
 * DEC-004, the shared heart entries, the card time in the device zone, and nothing of the Kudos tab leaking in.
 */
class AllKudosUiMapperTest {
    private val ict = ZoneId.of("Asia/Ho_Chi_Minh")
    private val records = listOf(
        sampleKudosRecord(id = "all-1", heartsCount = 4),
        sampleKudosRecord(id = "all-2", heartsCount = 0, sentByMe = true),
        sampleKudosRecord(id = "all-3", heartsCount = 2, heartedByMe = true),
    )

    private fun map(list: BlockState<List<KudosRecord>>, tail: AllKudosTail = AllKudosTail.Idle, zone: ZoneId = ict) =
        AllKudosUiMapper.toUi(KudosState(allKudosList = list, allKudosTail = tail), zone)

    private fun content(cards: List<KudosRecord>, loadingMore: Boolean = false, refreshing: Boolean = false) =
        AllKudosScreenUi(
            list = KudosBlockUi.Content(
                AllKudosPageUi(cards.map { KudosCardUiMapper.card(it, emptyMap(), ict) }, loadingMore),
            ),
            isRefreshing = refreshing,
        )

    @Test
    fun `before and while the first page loads the list shows its spinner`() {
        for (list in listOf(BlockState.Idle, BlockState.Loading)) {
            assertEquals(AllKudosScreenUi(KudosBlockUi.Loading, isRefreshing = false), map(list))
        }
    }

    @Test
    fun `loaded cards show newest first as the list holds them, through the card mapper`() {
        assertEquals(content(records), map(BlockState.Loaded(records)))
    }

    @Test
    fun `an empty first page is content with no cards, so the screen shows the empty text and no popup`() {
        assertEquals(content(emptyList()), map(BlockState.Loaded(emptyList())))
    }

    @Test
    fun `the small spinner after the last card shows only while the next page loads`() {
        assertEquals(content(records, loadingMore = true), map(BlockState.Loaded(records), AllKudosTail.LoadingMore))
        assertEquals(content(records), map(BlockState.Loaded(records), AllKudosTail.Idle)) // also after a failed page
        assertEquals(content(records), map(BlockState.Loaded(records), AllKudosTail.End))
    }

    @Test
    fun `a failed first page is blank, with the reload hint only after Close`() {
        assertEquals(AllKudosScreenUi(KudosBlockUi.Blank(showReloadHint = false), false), map(BlockState.Failed(null)))
        assertEquals(AllKudosScreenUi(KudosBlockUi.Blank(showReloadHint = true), false), map(BlockState.Dismissed))
    }

    @Test
    fun `a pull keeps the cards with the indicator, and a failed pull keeps them without it`() {
        assertEquals(content(records, refreshing = true), map(BlockState.Loaded(records, refreshing = true)))
        assertEquals(content(records), map(BlockState.Failed(records)))
    }

    @Test
    fun `a rejected session keeps the cards on screen and adds nothing, blank without cards`() {
        assertEquals(content(records), map(BlockState.SessionRejected(records)))
        assertEquals(AllKudosScreenUi(KudosBlockUi.Blank(false), false), map(BlockState.SessionRejected(null)))
    }

    @Test
    fun `hearts read the entry shared with the Kudos tab, else the row, and my own Kudos is disabled`() {
        val shared = mapOf("all-1" to HeartEntry(count = 5, hearted = true, pending = true))
        val state = KudosState(allKudosList = BlockState.Loaded(records), hearts = shared)

        val hearts = (AllKudosUiMapper.toUi(state, ict).list as KudosBlockUi.Content).value.cards.map { it.heart }

        assertEquals(
            listOf(
                KudosHeartUi(count = 5, hearted = true, pending = true, enabled = true),
                KudosHeartUi(count = 0, hearted = false, pending = false, enabled = false),
                KudosHeartUi(count = 2, hearted = true, pending = false, enabled = true),
            ),
            hearts,
        )
    }

    @Test
    fun `card times are in the device zone`() {
        val utc = map(BlockState.Loaded(records.take(1)), zone = ZoneId.of("UTC")).list as KudosBlockUi.Content
        val local = map(BlockState.Loaded(records.take(1))).list as KudosBlockUi.Content

        assertEquals("01:30 - 12/09/2026", utc.value.cards.single().time)
        assertEquals("08:30 - 12/09/2026", local.value.cards.single().time)
    }

    @Test
    fun `the Kudos tab's blocks, filter and refresh never reach the All Kudos list`() {
        val tabBusy = KudosState(
            highlight = BlockState.Loaded(records.take(1), refreshing = true),
            allKudos = BlockState.Failed(null),
            filter = KudosFilter(hashtagId = "hashtag-1", department = "CEVC1"),
            allKudosList = BlockState.Loaded(records),
        )

        val ui = AllKudosUiMapper.toUi(tabBusy, ict)

        assertEquals(content(records), ui)
        assertFalse(ui.isRefreshing)
        assertTrue(tabBusy.isRefreshing) // the tab's own indicator would show
    }
}
