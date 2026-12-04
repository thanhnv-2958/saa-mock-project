package com.thanhdnv.saa.e2e

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.e2e.support.E2EConfig
import com.thanhdnv.saa.e2e.support.SaaAppDriver
import com.thanhdnv.saa.e2e.support.pollUntil
import com.thanhdnv.saa.language.AppLanguage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * E6 (F004 SC-012, US003/US004/US006; F001 US006; F003 SC-009): the Awards tab, its award menu, Home's ABOUT AWARD and a
 * Home card's "Chi tiết", on the signed-in shell of the real app. Every test signs in fresh in Vietnamese, as E5 does.
 */
@E2E
@RunWith(AndroidJUnit4::class)
class AwardsE2ETest {
    @get:Rule
    val app = SaaAppDriver()

    private val screens get() = app.screens
    private val awards get() = app.awards
    private val account = E2EConfig.googleAccount

    @Test
    fun awardsTab_showsTopTalent_andTheMenuChangesTheAward_thenBackReturnsHome() {
        startSignedIn()

        awards.tapAwardsTab()

        assertTrue("Awards screen not shown", awards.awaitAwards())
        assertTrue("Top Talent not selected", screens.awaitText(TOP_TALENT))
        assertTrue("quantity 10 not shown", screens.isTextShown("10"))
        assertTrue("unit Cá nhân not shown", screens.isTextShown("Cá nhân"))
        assertTrue("prize 7.000.000 VNĐ not shown", screens.isTextShown("7.000.000 VNĐ"))

        awards.openSelector(selectedName = TOP_TALENT)
        awards.chooseAward(SIGNATURE)

        assertTrue("Signature individual prize not shown", screens.awaitText("5.000.000 VNĐ"))
        assertTrue("Signature team prize not shown", screens.isTextShown("8.000.000 VNĐ"))

        app.pressBack()
        assertTrue("Back from Awards did not return Home", screens.awaitHome())
    }

    @Test
    fun aboutAward_fromHome_opensAwardsOnTopTalent_atThePageTop() {
        startSignedIn()
        scrollAwardsToMvpThenBackToHome()

        awards.tapAboutAward()

        assertTrue("Awards screen not shown from ABOUT AWARD", awards.awaitAwards())
        assertTrue("Top Talent not selected after ABOUT AWARD", screens.awaitText(TOP_TALENT))
        assertTrue(
            "Awards not at the top after ABOUT AWARD",
            pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { awards.pageScrollPosition() == 0f },
        )
    }

    @Test
    fun homeCardDetail_afterASwipe_opensThatAward_atThePageTop_withoutTheComingSoonSnackbar() {
        startSignedIn()
        assertTrue("venue not shown on Home", screens.awaitText(VENUE, substring = true))
        assertTrue("countdown has no number", pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { screens.isCountdownShown() })
        assertTrue("first award not shown on Home", screens.awaitText(TOP_TALENT))
        scrollAwardsToMvpThenBackToHome()

        awards.swipeHomeAwardRowTo(TOP_PROJECT)
        awards.tapAwardDetail(TOP_PROJECT)

        assertFalse("coming-soon snackbar shown", screens.isTextShown(screens.text(R.string.home_coming_soon_snackbar)))
        assertTrue("Awards screen not shown from the card", awards.awaitAwards())
        assertTrue("Top Project not selected", screens.awaitText(TOP_PROJECT))
        assertTrue("quantity 02 not shown", screens.isTextShown("02"))
        assertTrue("prize 15.000.000 VNĐ not shown", screens.isTextShown("15.000.000 VNĐ"))
        assertTrue(
            "Awards not at the top after the card's Chi tiết",
            pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { awards.pageScrollPosition() == 0f },
        )
    }

    /**
     * Leaves the Awards page scrolled down to MVP's picture, then returns Home. The page keeps its scroll for the session,
     * so the next entry from Home must bring it back to the top (the "page at top" checks depend on this).
     */
    private fun scrollAwardsToMvpThenBackToHome() {
        awards.tapAwardsTab()
        assertTrue("Awards screen not shown", awards.awaitAwards())
        awards.openSelector(selectedName = TOP_TALENT)
        awards.chooseAward(MVP)
        assertTrue("MVP not selected", screens.awaitText(MVP))
        assertTrue(
            "choosing an award did not scroll the page to its picture",
            pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { (awards.pageScrollPosition() ?: 0f) > 0f },
        )
        app.pressBack()
        assertTrue("Home not shown after Back from Awards", screens.awaitHome())
    }

    /** Fresh sign-in in Vietnamese: the app keeps its language across tests, so each test sets its own. */
    private fun startSignedIn() {
        runBlocking { app.saveLanguage(AppLanguage.VN) }
        app.launchSignedOut()
        app.signIn(account)
    }

    private companion object {
        /** Seeded event venue (backend/supabase/seed.sql), as in E5. */
        const val VENUE = "Âu Cơ Art Center"
        const val TOP_TALENT = "Top Talent"
        const val TOP_PROJECT = "Top Project"
        const val SIGNATURE = "Signature 2025 - Creator"
        const val MVP = "MVP (Most Valuable Person)"
    }
}
