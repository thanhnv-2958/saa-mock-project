package com.thanhdnv.saa.ui.kudos

import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.kudos.HeartEntry
import com.thanhdnv.saa.kudos.KudoDetailData
import com.thanhdnv.saa.kudos.KudoDetailLookup
import com.thanhdnv.saa.kudos.KudoImage
import com.thanhdnv.saa.kudos.KudosState
import com.thanhdnv.saa.kudos.sampleAnonymousKudosRecord
import com.thanhdnv.saa.kudos.sampleKudoDetail
import com.thanhdnv.saa.kudos.sampleKudosRecord
import com.thanhdnv.saa.ui.kudos.components.KudoDetailCardUi
import com.thanhdnv.saa.ui.kudos.components.KudoDetailScreenUi
import com.thanhdnv.saa.ui.kudos.components.KudoImageUi
import com.thanhdnv.saa.ui.kudos.components.KudosBlockUi
import com.thanhdnv.saa.ui.kudos.components.KudosHeartUi
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Kudo detail as drawn (F005 DEC-006, SM-004, FR-286, FR-290): every row of DEC-006, the anonymous sender, the images
 * in position order, the heart shared with the tab and All Kudos, the time in the device zone, and nothing of the other
 * screens' blocks leaking in.
 */
class KudoDetailUiMapperTest {
    private val ict = ZoneId.of("Asia/Ho_Chi_Minh")
    private val detail = sampleKudoDetail(sampleKudosRecord(id = "kudos-7"), imageCount = 3)
    private val found = KudoDetailLookup.Found(detail)

    private fun map(block: BlockState<KudoDetailLookup>, zone: ZoneId = ict, requestedId: String = "kudos-7") =
        KudoDetailUiMapper.toUi(KudosState(kudoDetail = block), zone, requestedId)

    /** The card on screen; fails the test when the screen shows anything else. */
    @Suppress("UNCHECKED_CAST")
    private fun shown(ui: KudoDetailScreenUi): KudoDetailCardUi =
        (ui.content as KudosBlockUi.Content<KudoDetailCardUi?>).value!!

    private fun card(data: KudoDetailData = detail) = KudoDetailScreenUi(
        content = KudosBlockUi.Content(
            KudoDetailCardUi(
                KudosCardUiMapper.card(data.record, emptyMap(), ict),
                data.images.map { KudoImageUi(it.storagePath) },
            ),
        ),
        isRefreshing = false,
    )

    @Test
    fun `before and while the Kudos loads the screen shows its spinner`() {
        for (block in listOf(BlockState.Idle, BlockState.Loading)) {
            assertEquals(KudoDetailScreenUi(KudosBlockUi.Loading, isRefreshing = false), map(block))
        }
    }

    @Test
    fun `a found Kudos is the card through the card mapper, its images in position order`() {
        assertEquals(card(), map(BlockState.Loaded(found)))
        val ui = shown(map(BlockState.Loaded(found)))
        assertEquals(listOf("kudos-7/1.jpg", "kudos-7/2.jpg", "kudos-7/3.jpg"), ui.images.map { it.storagePath })
    }

    @Test
    fun `images come out by position whatever order the read left them in`() {
        val shuffled = detail.copy(images = listOf(KudoImage(3, "c.jpg"), KudoImage(1, "a.jpg"), KudoImage(2, "b.jpg")))

        val ui = shown(map(BlockState.Loaded(KudoDetailLookup.Found(shuffled))))

        assertEquals(listOf("a.jpg", "b.jpg", "c.jpg"), ui.images.map { it.storagePath })
    }

    @Test
    fun `a Kudos with no image has an empty strip`() {
        val none = sampleKudoDetail(sampleKudosRecord(id = "kudos-7"), imageCount = 0)

        val ui = shown(map(BlockState.Loaded(KudoDetailLookup.Found(none))))

        assertTrue(ui.images.isEmpty())
    }

    @Test
    fun `a Kudos that is gone is content with no card, so the screen shows the not-found text and no popup`() {
        val expected = KudoDetailScreenUi(KudosBlockUi.Content(null), isRefreshing = false)

        assertEquals(expected, map(BlockState.Loaded(KudoDetailLookup.NotFound)))
        assertEquals(expected, map(BlockState.Failed(KudoDetailLookup.NotFound))) // a failed pull keeps what was shown
    }

    @Test
    fun `a failed read is blank, with the reload hint only after Close`() {
        assertEquals(KudoDetailScreenUi(KudosBlockUi.Blank(showReloadHint = false), false), map(BlockState.Failed(null)))
        assertEquals(KudoDetailScreenUi(KudosBlockUi.Blank(showReloadHint = true), false), map(BlockState.Dismissed))
    }

    @Test
    fun `a pull keeps the card with the indicator, and a failed pull keeps it without it`() {
        assertEquals(card().copy(isRefreshing = true), map(BlockState.Loaded(found, refreshing = true)))
        assertEquals(card(), map(BlockState.Failed(found)))
    }

    @Test
    fun `a rejected session keeps the card on screen and adds nothing, blank without a card`() {
        assertEquals(card(), map(BlockState.SessionRejected(found)))
        assertEquals(KudoDetailScreenUi(KudosBlockUi.Blank(false), false), map(BlockState.SessionRejected(null)))
    }

    @Test
    fun `an anonymous Kudos shows the pseudonym only, the receiver unchanged`() {
        val anonymous = sampleKudoDetail(sampleAnonymousKudosRecord(id = "kudos-8"), imageCount = 1)

        val ui = shown(map(BlockState.Loaded(KudoDetailLookup.Found(anonymous)), requestedId = "kudos-8"))

        assertTrue(ui.card.sender.isAnonymous)
        assertEquals("Một người bạn", ui.card.sender.name)
        assertEquals("", ui.card.sender.departmentCode)
        assertEquals(0, ui.card.sender.stars)
        assertFalse(ui.card.receiver.isAnonymous)
        assertEquals("Trần Thị B", ui.card.receiver.name)
    }

    @Test
    fun `the heart reads the entry shared with the other screens, else the Kudos, and my own is disabled`() {
        val own = sampleKudoDetail(sampleKudosRecord(id = "own", heartsCount = 2, sentByMe = true))
        val shared = mapOf("kudos-7" to HeartEntry(count = 9, hearted = true, pending = true))

        fun heart(state: KudosState, id: String = "kudos-7") = shown(KudoDetailUiMapper.toUi(state, ict, id)).card.heart

        assertEquals(
            KudosHeartUi(count = 9, hearted = true, pending = true, enabled = true),
            heart(KudosState(kudoDetail = BlockState.Loaded(found), hearts = shared)),
        )
        assertEquals(
            KudosHeartUi(count = 3, hearted = false, pending = false, enabled = true),
            heart(KudosState(kudoDetail = BlockState.Loaded(found))),
        )
        assertEquals(
            KudosHeartUi(count = 2, hearted = false, pending = false, enabled = false),
            heart(KudosState(kudoDetail = BlockState.Loaded(KudoDetailLookup.Found(own))), id = "own"),
        )
    }

    @Test
    fun `the time is in the device zone`() {
        fun time(zone: ZoneId) =
            shown(map(BlockState.Loaded(found), zone)).card.time

        assertEquals("01:30 - 12/09/2026", time(ZoneId.of("UTC")))
        assertEquals("08:30 - 12/09/2026", time(ict))
    }

    @Test
    fun `the other screens' blocks and refresh never reach the detail`() {
        val busyElsewhere = KudosState(
            highlight = BlockState.Loaded(listOf(sampleKudosRecord()), refreshing = true),
            allKudos = BlockState.Failed(null),
            allKudosList = BlockState.Failed(null),
            kudoDetail = BlockState.Loaded(found),
        )

        assertEquals(card(), KudoDetailUiMapper.toUi(busyElsewhere, ict, "kudos-7"))
    }

    @Test
    fun `a Kudos that is not the one asked for is never drawn, whatever the block holds`() {
        val spinner = KudoDetailScreenUi(KudosBlockUi.Loading, isRefreshing = false)

        assertEquals(spinner, map(BlockState.Loaded(found), requestedId = "kudos-8"))
        assertEquals(spinner, map(BlockState.Failed(found), requestedId = "kudos-8"))
        assertEquals(card(), map(BlockState.Loaded(found), requestedId = "kudos-7"))
    }
}
