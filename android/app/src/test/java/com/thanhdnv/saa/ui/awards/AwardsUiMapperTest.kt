package com.thanhdnv.saa.ui.awards

import com.thanhdnv.saa.awards.AwardPrize
import com.thanhdnv.saa.awards.AwardRecord
import com.thanhdnv.saa.awards.AwardsScrollTarget
import com.thanhdnv.saa.awards.AwardsSelection
import com.thanhdnv.saa.awards.AwardsState
import com.thanhdnv.saa.content.LocalizedText
import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.awards.components.AwardDetailUi
import com.thanhdnv.saa.ui.awards.components.AwardOptionUi
import com.thanhdnv.saa.ui.awards.components.AwardPrizeUi
import com.thanhdnv.saa.ui.awards.components.AwardsDetailUi
import com.thanhdnv.saa.ui.awards.components.AwardsScreenUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every [BlockState] branch, the three languages with VN fallback, the selected award and its prizes (F004 A6-A12). */
class AwardsUiMapperTest {
    private fun map(
        awards: BlockState<List<AwardRecord>> = BlockState.Loaded(AWARDS),
        selection: AwardsSelection = AwardsSelection(),
        language: AppLanguage = AppLanguage.VN,
    ): AwardsScreenUi = AwardsUiMapper.toUi(AwardsState(awards, selection), language) { key -> IMAGES.getValue(key) }

    private fun selected(ui: AwardsScreenUi): AwardDetailUi = (ui.detail as AwardsDetailUi.Content).selected

    @Test
    fun idleAndLoadingShowTheSpinner() {
        for (state in listOf(BlockState.Idle, BlockState.Loading)) {
            assertEquals(AwardsScreenUi(AwardsDetailUi.Loading, isRefreshing = false), map(awards = state))
        }
    }

    @Test
    fun aFailureWithoutDataIsBlankAndShowsTheHintOnlyAfterClose() {
        assertEquals(AwardsDetailUi.Blank(showReloadHint = false), map(awards = BlockState.Failed(null)).detail)
        assertEquals(AwardsDetailUi.Blank(showReloadHint = false), map(awards = BlockState.SessionRejected(null)).detail)
        assertEquals(AwardsDetailUi.Blank(showReloadHint = true), map(awards = BlockState.Dismissed).detail)
    }

    @Test
    fun anEmptyListSaysThereAreNoAwards() {
        assertEquals(AwardsScreenUi(AwardsDetailUi.NoAwards, isRefreshing = false), map(awards = BlockState.Loaded(emptyList())))
    }

    @Test
    fun loadedDataListsEveryAwardInOrderAndShowsTheFirstInVietnamese() {
        val ui = map()

        val content = ui.detail as AwardsDetailUi.Content
        assertEquals(
            listOf(AwardOptionUi(TALENT_ID, "Top Talent"), AwardOptionUi(MVP_ID, "MVP"), AwardOptionUi(SIGNATURE_ID, "Signature 2025")),
            content.options,
        )
        assertEquals(
            AwardDetailUi(
                id = TALENT_ID,
                imageRes = TALENT_IMAGE,
                name = "Top Talent",
                description = "Dòng một.\nDòng hai.\n\nĐoạn mới.",
                quantity = "10",
                quantityUnit = "Đơn vị",
                prizes = listOf(AwardPrizeUi("7.000.000 VNĐ", "cho mỗi giải thưởng")),
            ),
            content.selected,
        )
        assertFalse(ui.isRefreshing)
    }

    @Test
    fun theSelectedIdPicksItsAwardWhateverTheScrollRequest() {
        for (scroll in listOf(null, AwardsScrollTarget.Top, AwardsScrollTarget.ImageBlock)) {
            assertEquals(SIGNATURE_ID, selected(map(selection = AwardsSelection(SIGNATURE_ID, scroll))).id)
        }
    }

    @Test
    fun anIdTheDataNoLongerHoldsFallsBackToTheFirstAward() {
        assertEquals(TALENT_ID, selected(map(selection = AwardsSelection("award-gone"))).id)
    }

    @Test
    fun anAwardWithoutPrizesHasNoPrizeRowsAndAShortQuantityIsPadded() {
        val mvp = selected(map(selection = AwardsSelection(MVP_ID)))

        assertEquals(emptyList<AwardPrizeUi>(), mvp.prizes)
        assertEquals("01", mvp.quantity)
        assertEquals(MVP_IMAGE, mvp.imageRes)
    }

    @Test
    fun severalPrizesKeepTheirOrder() {
        val signature = selected(map(selection = AwardsSelection(SIGNATURE_ID)))

        assertEquals(
            listOf(AwardPrizeUi("5.000.000 VNĐ", "cho giải cá nhân"), AwardPrizeUi("8.000.000 VNĐ", "cho giải tập thể")),
            signature.prizes,
        )
    }

    @Test
    fun englishPicksItsTextsAndMoneyFormatAndFallsBackToVietnamesePerField() {
        val ui = map(language = AppLanguage.EN, selection = AwardsSelection(SIGNATURE_ID))

        assertEquals("Top Talent EN", (ui.detail as AwardsDetailUi.Content).options.first().name)
        val signature = selected(ui)
        assertEquals("Signature 2025", signature.name) // EN blank -> VN
        assertEquals("Line one.\n\nNew paragraph.", signature.description) // breaks kept as they are
        assertEquals("Team", signature.quantityUnit)
        assertEquals(
            listOf(AwardPrizeUi("5,000,000 VND", "for an individual"), AwardPrizeUi("8,000,000 VND", "cho giải tập thể")),
            signature.prizes,
        )
    }

    @Test
    fun japanesePicksItsTextsAndMoneyFormatAndFallsBackToVietnamesePerField() {
        val signature = selected(map(language = AppLanguage.JA, selection = AwardsSelection(SIGNATURE_ID)))

        assertEquals("シグネチャー 2025", signature.name)
        assertEquals("Dòng một.\n\nĐoạn mới.", signature.description) // JA missing -> VN
        assertEquals("Tập thể", signature.quantityUnit) // JA blank -> VN
        assertEquals(listOf("5,000,000 VND", "8,000,000 VND"), signature.prizes.map(AwardPrizeUi::amount))
        assertEquals(listOf("個人賞", "cho giải tập thể"), signature.prizes.map(AwardPrizeUi::note))
    }

    @Test
    fun dataStaysBehindAFailureARejectionAndARefresh() {
        val stale = listOf(BlockState.Failed(AWARDS), BlockState.SessionRejected(AWARDS), BlockState.Loaded(AWARDS, refreshing = true))
        for (state in stale) {
            val ui = map(awards = state)

            assertEquals("$state", TALENT_ID, selected(ui).id)
            assertEquals("$state", state is BlockState.Loaded, ui.isRefreshing)
        }
    }

    @Test
    fun onlyARunningReloadShowsTheRefreshIndicator() {
        assertTrue(map(awards = BlockState.Loaded(AWARDS, refreshing = true)).isRefreshing)
        assertFalse(map(awards = BlockState.Loaded(AWARDS)).isRefreshing)
        assertFalse(map(awards = BlockState.Loading).isRefreshing)
    }

    private companion object {
        const val TALENT_ID = "award-top-talent"
        const val MVP_ID = "award-mvp"
        const val SIGNATURE_ID = "award-signature"
        const val TALENT_IMAGE = 11
        const val MVP_IMAGE = 12
        const val SIGNATURE_IMAGE = 13
        val IMAGES = mapOf("top_talent" to TALENT_IMAGE, "mvp" to MVP_IMAGE, "signature_2025_creator" to SIGNATURE_IMAGE)

        val AWARDS = listOf(
            AwardRecord(
                id = TALENT_ID,
                imageKey = "top_talent",
                name = LocalizedText("Top Talent", "Top Talent EN", null),
                description = LocalizedText("Dòng một.\nDòng hai.\n\nĐoạn mới.", null, null),
                quantity = 10,
                quantityUnit = LocalizedText("Đơn vị", "Unit", null),
                prizes = listOf(AwardPrize(7_000_000L, LocalizedText("cho mỗi giải thưởng", null, null))),
            ),
            AwardRecord(
                id = MVP_ID,
                imageKey = "mvp",
                name = LocalizedText("MVP", null, null),
                description = LocalizedText("Mô tả MVP", null, null),
                quantity = 1,
                quantityUnit = LocalizedText("Cá nhân", null, null),
                prizes = emptyList(),
            ),
            AwardRecord(
                id = SIGNATURE_ID,
                imageKey = "signature_2025_creator",
                name = LocalizedText("Signature 2025", " ", "シグネチャー 2025"),
                description = LocalizedText("Dòng một.\n\nĐoạn mới.", "Line one.\n\nNew paragraph.", null),
                quantity = 2,
                quantityUnit = LocalizedText("Tập thể", "Team", ""),
                prizes = listOf(
                    AwardPrize(5_000_000L, LocalizedText("cho giải cá nhân", "for an individual", "個人賞")),
                    AwardPrize(8_000_000L, LocalizedText("cho giải tập thể", null, null)),
                ),
            ),
        )
    }
}
