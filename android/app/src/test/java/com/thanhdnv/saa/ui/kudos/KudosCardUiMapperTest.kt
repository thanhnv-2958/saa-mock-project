package com.thanhdnv.saa.ui.kudos

import com.thanhdnv.saa.kudos.HeartEntry
import com.thanhdnv.saa.kudos.sampleKudosRecord
import com.thanhdnv.saa.ui.kudos.components.KudosCardUi
import com.thanhdnv.saa.ui.kudos.components.KudosHashtagUi
import com.thanhdnv.saa.ui.kudos.components.KudosHeartUi
import com.thanhdnv.saa.ui.kudos.components.KudosPersonUi
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** One Kudos card (F005 A6, A7, FR-211..FR-214; F006 BR-009): people, stars, local time, texts, hashtags and the heart. */
class KudosCardUiMapperTest {
    private val ict = ZoneId.of("Asia/Ho_Chi_Minh")

    @Test
    fun `a card shows both people with initials and stars, the local time, the texts and the hashtags`() {
        val card = KudosCardUiMapper.card(sampleKudosRecord(id = "kudos-1"), emptyMap(), ict)

        val expected = KudosCardUi(
            id = "kudos-1",
            sender = KudosPersonUi("NA", "Nguyễn Văn A", "CECV10", stars = 1, titleBadge = "Legend Hero"),
            receiver = KudosPersonUi("TB", "Trần Thị B", "CEVC1", stars = 3, titleBadge = null),
            time = "08:30 - 12/09/2026",
            title = "Cảm ơn",
            content = "Cảm ơn bạn đã hỗ trợ dự án.",
            hashtags = listOf(KudosHashtagUi("hashtag-1", "Dedicated")),
            heart = KudosHeartUi(count = 3, hearted = false, pending = false, enabled = true),
        )
        assertEquals(expected, card)
    }

    @Test
    fun `the time follows the device zone, not the zone the server wrote`() {
        val card = KudosCardUiMapper.card(sampleKudosRecord(), emptyMap(), ZoneOffset.UTC)

        assertEquals("01:30 - 12/09/2026", card.time)
    }

    @Test
    fun `the shared heart entry wins over the row, a pending write shows its spinner`() {
        val record = sampleKudosRecord(id = "kudos-1", heartsCount = 3, heartedByMe = false)

        val pending = KudosCardUiMapper.card(record, mapOf("kudos-1" to HeartEntry(3, false, pending = true)), ict)
        val written = KudosCardUiMapper.card(record, mapOf("kudos-1" to HeartEntry(4, true, pending = false)), ict)
        val otherKudosOnly = KudosCardUiMapper.card(record, mapOf("kudos-9" to HeartEntry(9, true, false)), ict)

        assertEquals(KudosHeartUi(3, hearted = false, pending = true, enabled = true), pending.heart)
        assertEquals(KudosHeartUi(4, hearted = true, pending = false, enabled = true), written.heart)
        assertEquals(KudosHeartUi(3, hearted = false, pending = false, enabled = true), otherKudosOnly.heart)
    }

    @Test
    fun `my own kudos shows its count with the heart disabled`() {
        val record = sampleKudosRecord(id = "kudos-4", heartsCount = 2, sentByMe = true)

        val card = KudosCardUiMapper.card(record, mapOf("kudos-4" to HeartEntry(2, false, false)), ict)

        assertEquals(KudosHeartUi(2, hearted = false, pending = false, enabled = false), card.heart)
    }

    @Test
    fun `stars follow the kudos each person received, 0 below 10`() {
        val record = sampleKudosRecord().let {
            it.copy(sender = it.sender!!.copy(kudosReceived = 9), receiver = it.receiver.copy(kudosReceived = 20))
        }

        val card = KudosCardUiMapper.card(record, emptyMap(), ict)

        assertEquals(0, card.sender.stars)
        assertEquals(2, card.receiver.stars)
    }

    @Test
    fun `a missing or blank title is hidden and an empty hashtag list stays empty`() {
        val noTitle = KudosCardUiMapper.card(sampleKudosRecord().copy(title = null), emptyMap(), ict)
        val blank = KudosCardUiMapper.card(sampleKudosRecord().copy(title = "  ", hashtags = emptyList()), emptyMap(), ict)

        assertNull(noTitle.title)
        assertNull(blank.title)
        assertEquals(emptyList<KudosHashtagUi>(), blank.hashtags)
    }

    @Test
    fun `an anonymous kudos shows the pseudonym with no initials, department, stars or chip, the receiver unchanged`() {
        val record = sampleKudosRecord(id = "kudos-5").copy(sender = null, anonymousName = "Người gửi bí ẩn")

        val card = KudosCardUiMapper.card(record, emptyMap(), ict)

        val anonymous = KudosPersonUi(initials = "", name = "Người gửi bí ẩn", departmentCode = "", stars = 0, titleBadge = null, isAnonymous = true)
        assertEquals(anonymous, card.sender)
        assertEquals(KudosPersonUi("TB", "Trần Thị B", "CEVC1", stars = 3, titleBadge = null), card.receiver)
        assertEquals(false, card.receiver.isAnonymous)
        assertEquals(false, KudosCardUiMapper.card(sampleKudosRecord(), emptyMap(), ict).sender.isAnonymous)
    }

    @Test
    fun `my own anonymous kudos keeps its count with the heart disabled, the shared entry still wins`() {
        val record = sampleKudosRecord(id = "kudos-6", heartsCount = 2, sentByMe = true).copy(sender = null, anonymousName = "Ẩn danh")

        val own = KudosCardUiMapper.card(record, emptyMap(), ict)
        val shared = KudosCardUiMapper.card(record, mapOf("kudos-6" to HeartEntry(5, false, false)), ict)

        assertEquals(KudosHeartUi(2, hearted = false, pending = false, enabled = false), own.heart)
        assertEquals(KudosHeartUi(5, hearted = false, pending = false, enabled = false), shared.heart)
    }

    @Test
    fun `initials take the first letter of the first and the last word, upper case`() {
        assertEquals("HX", KudosCardUiMapper.initials("Huỳnh Dương Xuân"))
        assertEquals("ĐH", KudosCardUiMapper.initials("  đỗ   hoàng hiệp "))
        assertEquals("L", KudosCardUiMapper.initials("Linh"))
        assertEquals("", KudosCardUiMapper.initials("   "))
    }
}
