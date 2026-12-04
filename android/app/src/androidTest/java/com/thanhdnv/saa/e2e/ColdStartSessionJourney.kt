package com.thanhdnv.saa.e2e

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.e2e.support.E2EConfig
import com.thanhdnv.saa.e2e.support.SaaAppDriver
import com.thanhdnv.saa.e2e.support.holdsFor
import com.thanhdnv.saa.e2e.support.pollUntil
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * User-level smoke check of a cold start with a stored session (Awards plan, C-1): Home shows the event with no
 * load-error popup, and the Awards tab shows its awards. Before the SDK restores the session, the first request can go
 * out with the publishable key (role anon); RLS then answers `200 []`, which the app reads as a failed load.
 *
 * This journey does not guard C-1: reverting the fix (M-C1) leaves it green on the device, whose SDK restores the
 * session before the first request. The JVM `ColdStartContentRequestTest` owns C-1 and goes red on that mutation.
 *
 * Host actions between steps: none; each step is its own cold start (force-stop, then launch).
 */
@E2E
@RunWith(AndroidJUnit4::class)
class ColdStartSessionJourney {
    @get:Rule
    val app = SaaAppDriver()

    private val screens get() = app.screens
    private val account = E2EConfig.googleAccount

    @Test
    @E2EJourneyStep
    fun step1_signIn_thenHandOverTheSession() {
        app.launchSignedOut()
        app.signIn(account)
        app.handOverSession()
    }

    @Test
    @E2EJourneyStep
    fun step2_coldStartWithStoredSession_showsHomeData_withNoPopup_andAwardsData() {
        app.launch()
        assertTrue("Home not shown on the cold start", screens.awaitHome())
        assertTrue(
            "neither the event nor the load-error popup shown",
            pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { screens.isTextShown(VENUE, substring = true) || screens.isLoadErrorShown() },
        )
        assertFalse("load-error popup on a cold start with a stored session", screens.isLoadErrorShown())
        assertTrue("event venue not shown on the cold start", screens.isTextShown(VENUE, substring = true))
        assertTrue("first award not shown on Home after the cold start", screens.awaitText(TOP_TALENT))
        assertTrue("load-error popup opened after the cold start", holdsFor(E2EConfig.ABSENCE_WINDOW_MS) { !screens.isLoadErrorShown() })

        app.awards.tapAwardsTab()

        assertTrue("Awards screen not shown", app.awards.awaitAwards())
        assertTrue("Awards shows no award after the cold start", screens.awaitText(TOP_TALENT))
        assertFalse("Awards shows the empty copy", screens.isTextShown(screens.text(R.string.home_awards_empty)))
    }

    private companion object {
        /** Seeded event venue (backend/supabase/seed.sql), as in E5. */
        const val VENUE = "Âu Cơ Art Center"
        const val TOP_TALENT = "Top Talent"
    }
}
