package com.thanhdnv.saa.e2e

import androidx.compose.ui.test.hasText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.e2e.support.AllKudosScreenDriver
import com.thanhdnv.saa.e2e.support.E2EConfig
import com.thanhdnv.saa.e2e.support.KudoDetailScreenDriver
import com.thanhdnv.saa.e2e.support.KudosScreenDriver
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
 * The Kudo detail on the real app with the local Supabase (F005 US012/US013/US015/US016, SC-017 E2E part, SC-018 live
 * images; F001 Back and the bottom tab). The seed's three newest Kudos carry 5, 1 and 0 images; the newest is sent by a
 * sunner the E2E account is linked to, the third is anonymous (kudos-e2e-fixture.sql leaves the anonymous one as seeded).
 *
 * Test 1 starts on the Kudos tab, so its taps land on the ALL KUDOS section: the newest Kudos (5 images), the viewer, then
 * the anonymous one. Test 2 starts on All Kudos and checks that the list keeps its position over a detail round trip.
 */
@E2E
@RunWith(AndroidJUnit4::class)
class KudoDetailE2ETest {
    @get:Rule
    val app = SaaAppDriver()

    private val screens get() = app.screens
    private val kudos by lazy { KudosScreenDriver(app.compose, screens) }
    private val allKudos by lazy { AllKudosScreenDriver(app.compose, screens) }
    private val detail by lazy { KudoDetailScreenDriver(app.compose, screens) }
    private val account = E2EConfig.googleAccount

    @Test
    fun detailFromKudosTab_showsFullKudosWithImages_viewerSwipesAndBackClosesIt_backReturnsToTheTab() {
        startSignedIn()
        kudos.tapKudosTab()
        assertTrue("Highlight page 1/5 not shown", screens.awaitText("1/5"))

        val headingBefore = detail.revealAllKudosCardDetail(NEWEST)
        assertFalse("ALL KUDOS title not on the Kudos tab", headingBefore.isNaN())
        detail.tapAllKudosCardDetail(NEWEST)

        assertTrue("Kudo detail card not shown", detail.awaitDetail())
        assertTrue("top bar 'Kudo' not shown", screens.isTextShown(screens.text(R.string.kudo_detail_title)))
        assertFalse("shell header still shown on the Kudo detail", allKudos.isShellHeaderShown())
        assertTrue("bottom bar Kudos tab not selected on the Kudo detail", allKudos.isKudosTabSelected())
        for (position in 1..NEWEST_IMAGES) {
            assertTrue("image tile $position of $NEWEST_IMAGES not shown", detail.awaitTile(position))
        }
        assertFalse("a sixth image tile shown: the newest Kudos has $NEWEST_IMAGES", detail.isTileShown(NEWEST_IMAGES + 1))
        assertTrue("control: a named Kudos shows its sender's department code", detail.senderDepartmentCodeShown())

        detail.tapTile(TILE_OPENED)
        assertTrue("tile $TILE_OPENED did not open the viewer", detail.awaitViewerPage(TILE_OPENED, NEWEST_IMAGES))
        detail.swipeViewerLeft()
        assertTrue("swipe did not move the viewer to image ${TILE_OPENED + 1}", detail.awaitViewerPage(TILE_OPENED + 1, NEWEST_IMAGES))
        assertTrue("the swipe closed the viewer", detail.isViewerShown())

        app.pressBack()
        assertTrue("system Back did not close the viewer", detail.awaitViewerGone())
        assertTrue("system Back on the viewer closed the Kudo detail too", detail.isDetailShown())

        detail.tapDetailBack()
        assertTrue("top-bar back did not leave the Kudo detail", detail.awaitDetailGone())
        assertTrue("bottom bar Kudos tab not selected after the back", allKudos.isKudosTabSelected())
        assertTrue("ALL KUDOS not on the tab after the back", detail.awaitAllKudosHeading())
        assertTrue(
            "the tab lost its position: ALL KUDOS moved from $headingBefore",
            pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { detail.allKudosHeadingY() == headingBefore },
        )

        val anonymousBefore = detail.revealAllKudosCardDetail(ANONYMOUS)
        assertFalse("ALL KUDOS title lost before the anonymous Kudos", anonymousBefore.isNaN())
        detail.tapAllKudosCardDetail(ANONYMOUS)
        assertTrue("anonymous Kudos detail not shown", detail.awaitDetail())
        assertTrue(
            "anonymous sender label not shown",
            detail.isInCard(hasText(screens.text(R.string.kudos_anonymous_sender))),
        )
        assertTrue("anonymous alias not shown", detail.isInCard(hasText(ANONYMOUS_ALIAS)))
        assertFalse("a department code shows on an anonymous sender", detail.senderDepartmentCodeShown())
        assertFalse("an image tile is drawn on a Kudos with no images", detail.isTileShown(1))

        detail.tapDetailBack()
        assertTrue("top-bar back did not leave the anonymous Kudos", detail.awaitDetailGone())
        assertTrue("ALL KUDOS not on the tab after the second back", detail.awaitAllKudosHeading())
    }

    @Test
    fun detailFromAllKudos_cardBodyOpensIt_systemBackReturnsToAllKudosAtTheSamePosition_reTapKudosGoesToTheTab() {
        startSignedIn()
        kudos.tapKudosTab()
        assertTrue("Highlight page 1/5 not shown", screens.awaitText("1/5"))
        allKudos.tapViewAllKudos()
        assertTrue("All Kudos not open", allKudos.awaitOpen())

        val seen = linkedSetOf<String>()
        allKudos.loadUntil(seen, target = TWO_PAGE_CARDS)
        assertTrue("only ${seen.size} cards after two pages; need $TWO_PAGE_CARDS", seen.size >= TWO_PAGE_CARDS)
        // The walk ends with the last card at the top of the viewport: fully on screen, so its body takes the tap.
        val noted = allKudos.firstCardId() ?: throw AssertionError("no card on screen after two pages")

        detail.tapAllKudosCardBody(noted)
        assertTrue("card body did not open the Kudo detail", detail.awaitDetail())

        app.pressBack()
        assertTrue("system Back did not return to All Kudos", allKudos.awaitOpen())
        assertFalse("All Kudos shows a reload spinner after the back", detail.isLoadingShown())
        assertTrue(
            "All Kudos did not keep its position: first card is not the noted one",
            pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { allKudos.firstCardId() == noted },
        )

        detail.tapAllKudosCardBody(noted)
        assertTrue("second open of the Kudo detail not shown", detail.awaitDetail())
        kudos.tapKudosTab()
        assertTrue("re-tapping Kudos did not show the tab", allKudos.awaitViewAllKudosDisplayed())
        assertFalse("All Kudos still open after re-tapping Kudos", allKudos.isListShown())
        assertFalse("Kudo detail still open after re-tapping Kudos", detail.isDetailShown())
    }

    /** Fresh sign-in in Vietnamese: the app keeps its language across tests, so each test sets its own. */
    private fun startSignedIn() {
        runBlocking { app.saveLanguage(AppLanguage.VN) }
        app.launchSignedOut()
        app.signIn(account)
    }

    private companion object {
        /** Positions in the ALL KUDOS section of the Kudos tab, newest first (the 02 seed). */
        const val NEWEST = 0
        const val ANONYMOUS = 2
        const val NEWEST_IMAGES = 5
        const val TILE_OPENED = 3

        /** The anonymous Kudos of the 02 seed: its sender is masked, so only the alias shows. */
        const val ANONYMOUS_ALIAS = "Anh Hùng Xạ Điêu"

        /** Two pages of All Kudos (ALL_KUDOS_PAGE_SIZE = 10): distinct ids, so a repeated page cannot pass. */
        const val TWO_PAGE_CARDS = 20
    }
}
