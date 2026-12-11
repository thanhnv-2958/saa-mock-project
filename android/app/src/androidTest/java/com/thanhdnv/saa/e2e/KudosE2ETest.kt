package com.thanhdnv.saa.e2e

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.e2e.support.AllKudosScreenDriver
import com.thanhdnv.saa.e2e.support.E2EConfig
import com.thanhdnv.saa.e2e.support.KudosScreenDriver
import com.thanhdnv.saa.e2e.support.SaaAppDriver
import com.thanhdnv.saa.e2e.support.holdsFor
import com.thanhdnv.saa.e2e.support.pollUntil
import com.thanhdnv.saa.language.AppLanguage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * E7 (F005 US001/US002/US006/US007, F006 SC-011/US001/US002/US003/US006, F001 SC-009, F003 SC-011): the Kudos tab on the
 * real app with the local Supabase. The data comes from supabase/seed_kudos.sql, and kudos-e2e-fixture.sql links the E2E
 * account to the sunner Huỳnh Dương Xuân Nhật (sender of the newest kudos) and makes today a special day. Every test
 * signs in fresh in Vietnamese, as E6 does.
 *
 * The All Kudos test (E7 step 4, F005 US009/US010, SC-009 live) walks the paged list on the live keyset and checks that
 * the tab keeps its position across the round trip.
 */
@E2E
@RunWith(AndroidJUnit4::class)
class KudosE2ETest {
    @get:Rule
    val app = SaaAppDriver()

    private val screens get() = app.screens
    private val kudos by lazy { KudosScreenDriver(app.compose, screens) }
    private val allKudos by lazy { AllKudosScreenDriver(app.compose, screens) }
    private val account = E2EConfig.googleAccount

    @Test
    fun kudosTab_hashtagFilterNarrowsEveryCard_andChoosingItAgainClearsIt() {
        startSignedIn()

        kudos.tapKudosTab()

        assertTrue("Highlight page 1/5 not shown", screens.awaitText("1/5"))
        assertTrue("Spotlight total 388 KUDOS not shown", screens.isTextShown(kudos.plural(R.plurals.kudos_spotlight_total, 388)))
        kudos.tapNextHighlightPage()
        assertTrue("Highlight did not move to 2/5", screens.awaitText("2/5"))

        kudos.chooseFilter(R.string.kudos_filter_hashtag, shown = screens.text(R.string.kudos_filter_hashtag), option = DEDICATED)
        assertTrue("hashtag filter not shown as #Dedicated", kudos.awaitFilter(R.string.kudos_filter_hashtag, DEDICATED))
        assertTrue("Highlight did not restart at 1/5", screens.awaitText("1/5"))
        assertTrue("a card does not show $DEDICATED", kudos.everyCardShows(DEDICATED))

        kudos.chooseFilter(R.string.kudos_filter_hashtag, shown = DEDICATED, option = DEDICATED)
        assertTrue("choosing #Dedicated again did not clear the filter", kudos.awaitFilter(R.string.kudos_filter_hashtag, screens.text(R.string.kudos_filter_hashtag)))
    }

    @Test
    fun heart_onAKudosFromSomeoneElse_addsThenRemovesMyHeart_andMyOwnKudosCannotBeHearted() {
        startSignedIn()
        kudos.tapKudosTab()
        assertTrue("Highlight page 1/5 not shown", screens.awaitText("1/5"))

        // Kudos 5 (the Highlight's first card) has 8 hearts in the seed, none from the E2E account.
        kudos.tapHeart(kudos.heartDescription(8, R.string.a11y_kudos_heart_off))
        assertTrue("heart not added: 9 hearted", kudos.awaitHeart(kudos.heartDescription(9, R.string.a11y_kudos_heart_on)))

        kudos.tapHeart(kudos.heartDescription(9, R.string.a11y_kudos_heart_on))
        assertTrue("heart not removed: back to 8", kudos.awaitHeart(kudos.heartDescription(8, R.string.a11y_kudos_heart_off)))

        // The newest kudos was sent by the E2E account's sunner: a grey heart, and a tap changes nothing.
        val own = kudos.heartDescription(0, R.string.a11y_kudos_heart_disabled)
        assertTrue("own kudos heart not shown disabled", kudos.awaitHeart(own))
        kudos.tapDisabledHeart(own)
        assertTrue("own kudos heart changed after a tap", holdsFor(OWN_HEART_WINDOW_MS) { kudos.isHeartShown(own) })
    }

    @Test
    fun homeFab_opensKudosAtTheTop_keepsTheFilter_showsX2_andCopyLinkToasts() {
        startSignedIn()

        kudos.tapFabKudos()
        assertTrue("Kudos banner not shown after FAB S", kudos.awaitBanner())
        assertTrue("Kudos not at the top after FAB S", pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { screens.homeScrollPosition() == 0f })
        kudos.chooseFilter(R.string.kudos_filter_hashtag, shown = screens.text(R.string.kudos_filter_hashtag), option = DEDICATED)
        assertTrue("filter not set before leaving", kudos.awaitFilter(R.string.kudos_filter_hashtag, DEDICATED))

        kudos.tapHomeTab()
        assertTrue("Home not shown after its tab", screens.awaitHome())
        kudos.tapFabKudos()

        assertTrue("filter not kept after FAB S", kudos.awaitFilter(R.string.kudos_filter_hashtag, DEDICATED))
        assertTrue("Kudos not at the top on the second FAB S", pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { screens.homeScrollPosition() == 0f })
        assertTrue("x2 badge not beside Số tim bạn nhận được", kudos.awaitDoubleBadgeBesideHearts())
        kudos.tapFirstCopyLink()
        assertTrue("copy-link toast not shown", screens.awaitText(screens.text(R.string.kudos_link_copied_toast)))
        assertFalse("coming-soon toast shown", screens.isTextShown(screens.text(R.string.home_coming_soon_snackbar)))
    }

    /**
     * Kudos -> View all Kudos -> the list pages on scroll (30 distinct ids over three pages) -> top-bar back to the tab
     * with "View all Kudos" still on screen -> reopen at the top -> system Back to the Kudos tab, not Home.
     */
    @Test
    fun viewAllKudos_scrollLoadsMorePages_backKeepsTheTabPosition_reopenStartsAtTheTop_andSystemBackReturnsToKudos() {
        startSignedIn()
        kudos.tapKudosTab()
        assertTrue("Highlight page 1/5 not shown", screens.awaitText("1/5"))

        allKudos.tapViewAllKudos()
        assertTrue("All Kudos title not shown", allKudos.awaitOpen())
        assertTrue("ALL KUDOS heading not shown", screens.awaitText(screens.text(R.string.kudos_title_all)))
        assertFalse("shell header still shown on All Kudos", allKudos.isShellHeaderShown())
        assertTrue("bottom bar Kudos tab not selected on All Kudos", allKudos.isKudosTabSelected())

        val seen = linkedSetOf<String>()
        allKudos.walkLoadedCards(seen)
        assertTrue("first page shows ${seen.size} cards, expected at least 10", seen.size >= FIRST_PAGE_CARDS)
        val firstCard = seen.first()

        allKudos.loadUntil(seen, target = DISTINCT_CARDS)
        assertTrue("only ${seen.size} distinct cards after three pages; need $DISTINCT_CARDS", seen.size >= DISTINCT_CARDS)

        allKudos.tapBack()
        assertTrue("Kudos tab not back with View all Kudos on screen", allKudos.awaitViewAllKudosDisplayed())
        assertTrue("All Kudos still shown after its back", pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { !allKudos.isListShown() })

        allKudos.tapViewAllKudos()
        assertTrue("All Kudos not reopened", allKudos.awaitOpen())
        assertTrue(
            "reopened All Kudos does not start at the top (first card was not $firstCard)",
            pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { allKudos.firstCardId() == firstCard },
        )

        app.pressBack()
        assertTrue(
            "system Back did not return to the Kudos tab",
            pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { allKudos.isKudosTabSelected() && !allKudos.isListShown() },
        )
        assertTrue("View all Kudos not shown after system Back", allKudos.awaitViewAllKudosDisplayed())
    }

    /** Fresh sign-in in Vietnamese: the app keeps its language across tests, so each test sets its own. */
    private fun startSignedIn() {
        runBlocking { app.saveLanguage(AppLanguage.VN) }
        app.launchSignedOut()
        app.signIn(account)
    }

    private companion object {
        /** The seeded hashtag on about half the kudos (odd numbers); the menu shows it with its "#". */
        const val DEDICATED = "#Dedicated"

        /** How long the disabled heart must stay as it was after a tap: a write would change the count at once. */
        const val OWN_HEART_WINDOW_MS = 3_000L

        /** One All Kudos page (ALL_KUDOS_PAGE_SIZE). At least, not exactly: a walk past the last card can already hold page 2. */
        const val FIRST_PAGE_CARDS = 10

        /** Three pages of the seeded 388 kudos (SC-009 live keyset): distinct ids, so a repeated page cannot pass. */
        const val DISTINCT_CARDS = 30
    }
}
