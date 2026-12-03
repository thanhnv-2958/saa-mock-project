package com.thanhdnv.saa.e2e

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.e2e.support.E2EConfig
import com.thanhdnv.saa.e2e.support.SaaAppDriver
import com.thanhdnv.saa.e2e.support.holdsFor
import com.thanhdnv.saa.e2e.support.pollUntil
import com.thanhdnv.saa.language.AppLanguage
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * E5 (Home brief AC 1-5): the signed-in Home shows the SAA 2025 event and the six awards from the local Supabase,
 * switches language on its own header without a reload, keeps its cards through a pull-to-refresh, and keeps its data
 * and scroll position through a Profile round trip. Every test starts in Vietnamese on a fresh sign-in.
 */
@E2E
@RunWith(AndroidJUnit4::class)
class HomeContentE2ETest {
    @get:Rule
    val app = SaaAppDriver()

    private val screens get() = app.screens
    private val account = E2EConfig.googleAccount

    /** Seeded event venue (backend/supabase/seed.sql), the same copy in every language. */
    private val venue = "Âu Cơ Art Center"
    private val firstAward = "Top Talent"
    private val lastAward = "MVP (Most Valuable Person)"

    @Test
    fun homeShowsTheEventAndTheAwardsFromSupabase_inVietnamese() {
        startSignedIn(AppLanguage.VN)

        assertTrue("venue not shown", screens.awaitText(venue, substring = true))
        assertTrue("date 26/12/2026 not shown", screens.awaitText("26/12/2026", substring = true))
        assertTrue("countdown has no number", pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { screens.isCountdownShown() })
        assertTrue("first award not shown", screens.awaitText(firstAward))
        screens.scrollAwardsTo(index = AWARD_COUNT - 1)
        assertTrue("the last award not shown after scrolling the row", screens.awaitText(lastAward))
    }

    @Test
    fun switchingToEnglishOnTheHomeHeader_changesTheDateAndTheAwardCopy_withoutALoad() {
        startSignedIn(AppLanguage.VN)
        assertTrue("date not shown in VN", screens.awaitText("26/12/2026", substring = true))
        assertTrue("award copy not shown in VN", screens.awaitText("Giải thưởng Top Talent vinh danh", substring = true))

        screens.selectLanguage(AppLanguage.EN)

        assertTrue("date not shown in EN", screens.awaitText("Dec 26, 2026", substring = true))
        assertTrue("award copy not shown in EN", screens.awaitText("The Top Talent award honors", substring = true))
        assertTrue("Home reloaded for the language change", holdsFor(NO_RELOAD_WINDOW_MS) { !screens.isHomeLoadingShown() })
    }

    @Test
    fun pullToRefresh_keepsTheAwardCardsOnScreen() {
        startSignedIn(AppLanguage.VN)
        assertTrue("first award not shown", screens.awaitText(firstAward))

        screens.pullHomeDown()

        assertTrue("award cards left the screen after the pull", holdsFor(NO_RELOAD_WINDOW_MS) { screens.isTextShown(firstAward) })
    }

    @Test
    fun profileRoundTrip_keepsTheHomeDataAndTheScrollPosition() {
        startSignedIn(AppLanguage.VN)
        assertTrue("venue not shown", screens.awaitText(venue, substring = true))
        assertTrue("first award not shown", screens.awaitText(firstAward))
        screens.scrollHomeDown()
        val scrolled: Float = checkNotNull(screens.homeScrollPosition()) { "Home has no vertical scroll position" }
        assertTrue("Home did not scroll down", scrolled > 0f)

        app.openProfile(account)
        app.backFromProfileToHome()

        assertTrue("venue lost after the Profile round trip", screens.isTextShown(venue, substring = true))
        assertTrue("Home reloaded after the Profile round trip", holdsFor(NO_RELOAD_WINDOW_MS) { !screens.isHomeLoadingShown() })
        val afterRoundTrip: Float = checkNotNull(screens.homeScrollPosition()) { "Home lost its scroll container" }
        assertTrue("scroll position changed: $scrolled -> $afterRoundTrip", abs(afterRoundTrip - scrolled) <= SCROLL_TOLERANCE_PX)
    }

    /** Fresh sign-in in [language]: the app keeps its language across tests, so each test sets its own. */
    private fun startSignedIn(language: AppLanguage) {
        runBlocking { app.saveLanguage(language) }
        app.launchSignedOut()
        app.signIn(account)
    }

    private companion object {
        /** How long Home must stay on screen unchanged after an action that must not reload it. */
        const val NO_RELOAD_WINDOW_MS = 3_000L
        const val AWARD_COUNT = 6
        const val SCROLL_TOLERANCE_PX = 1f
    }
}
