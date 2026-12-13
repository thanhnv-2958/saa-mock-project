package com.thanhdnv.saa.ui.kudos

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.thanhdnv.saa.R
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.kudos.AllKudosPaging
import com.thanhdnv.saa.kudos.KudosViewModel
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.language.ProvideAppLocale
import com.thanhdnv.saa.ui.navigation.FakeSessionAuthRepository
import com.thanhdnv.saa.ui.shell.ScriptedKudosHeartRepository
import com.thanhdnv.saa.ui.shell.ScriptedKudosRepository
import com.thanhdnv.saa.ui.shell.allKudosCard
import com.thanhdnv.saa.ui.shell.allKudosFeed
import com.thanhdnv.saa.ui.shell.allKudosList
import com.thanhdnv.saa.ui.shell.rememberShellToast
import com.thanhdnv.saa.ui.theme.SaaTheme
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The load-more trigger of [AllKudosRoute] (F005 A20, ALG-004, FR-272, FR-274) and its pinned frame (FR-270): nearing
 * the end asks for the next page once, however the list moves meanwhile; after a failed page, staying at the end asks
 * nothing (no loop) and scrolling away and back asks once more; at the end of the list nothing is asked; the top bar and
 * the title block stay where they are while the cards scroll. Counted at the repository: one count = one request.
 */
@RunWith(AndroidJUnit4::class)
class AllKudosRouteLoadMoreTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val kudos = ScriptedKudosRepository()
    private val pages get() = kudos.allKudosPages

    /** All Kudos on its own over [feed] Kudos, opened the way the "View all Kudos" tap opens it, with the shell toast. */
    private fun launch(feed: Int) {
        pages.feed = allKudosFeed(feed)
        val auth = FakeSessionAuthRepository(AuthSessionState.SignedIn("sunner@example.invalid"))
        val viewModel = KudosViewModel(auth, kudos, ScriptedKudosHeartRepository())
        compose.runOnUiThread { viewModel.onAllKudosOpened() }
        compose.setContent {
            ProvideAppLocale(AppLanguage.VN) {
                SaaTheme {
                    val toast = rememberShellToast()
                    Box(Modifier.fillMaxSize()) {
                        AllKudosRoute(viewModel, rememberLazyListState(), errorPopupAllowed = true,
                            showToast = toast::show, onComingSoon = {}, onOpenKudoDetail = {}, onBack = {},
                            modifier = Modifier.fillMaxSize())
                        toast.Host(Modifier.align(Alignment.BottomCenter))
                    }
                }
            }
        }
        waitFor { count(allKudosCard("all-1")) == 1 }
    }

    private fun count(matcher: SemanticsMatcher) = compose.onAllNodes(matcher).fetchSemanticsNodes().size

    private fun waitFor(condition: () -> Boolean) = compose.waitUntil(TIMEOUT_MS, condition)

    private fun scrollTo(index: Int) {
        compose.onNode(allKudosList).performScrollToIndex(index)
        compose.waitForIdle()
    }

    /** The list's next page is in: the bottom spinner is gone after [requests] requests. */
    private fun awaitRequests(requests: Int) =
        waitFor { pages.calls.get() == requests && count(hasTestTag("allKudosLoadingMore")) == 0 }

    private fun loadErrorText(): String {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val vn = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(AppLanguage.VN.localeTag)) }
        return context.createConfigurationContext(vn).getString(R.string.home_load_error_message)
    }

    @Test
    fun nearingTheEndAsksForTheNextPageOnceHoweverTheListMovesMeanwhile() {
        launch(feed = 25)
        val gate = CompletableDeferred<Unit>()
        pages.gate = gate

        scrollTo(7)
        scrollTo(9)
        scrollTo(8)

        waitFor { pages.calls.get() == 2 }
        gate.complete(Unit)
        awaitRequests(2)
        scrollTo(12) // inside the second page, short of its end
        assertEquals(2, pages.calls.get())
        assertEquals(AllKudosPaging.cursor(pages.feed.take(10)), pages.cursors[1])
    }

    @Test
    fun afterAFailedPageStayingAtTheEndAsksNothingAndScrollingAwayAndBackAsksOnce() {
        launch(feed = 25)
        pages.failNextPages = true
        scrollTo(9)
        awaitRequests(2)
        waitFor { count(hasText(loadErrorText())) == 1 }

        scrollTo(9)
        compose.mainClock.advanceTimeBy(STAY_MS)
        compose.waitForIdle()
        assertEquals("staying at the end asked again", 2, pages.calls.get())

        pages.failNextPages = false
        scrollTo(0)
        scrollTo(9)
        awaitRequests(3)
        scrollTo(12)
        assertEquals(1, count(allKudosCard("all-13")))
        assertEquals(pages.cursors[1], pages.cursors[2]) // the failed page, asked again
    }

    @Test
    fun atTheEndOfTheListNothingMoreIsAsked() {
        launch(feed = 15) // 10, then 5: the second page is the last
        scrollTo(9)
        awaitRequests(2)

        scrollTo(14)
        scrollTo(0)
        scrollTo(14)

        assertEquals(1, count(allKudosCard("all-15")))
        assertEquals(2, pages.calls.get())
        assertEquals(0, count(hasTestTag("allKudosLoadingMore")))
    }

    @Test
    fun theTopBarAndTheTitleBlockStayPutWhileTheCardsScroll() {
        launch(feed = 25)
        fun top(text: String) = compose.onNodeWithText(text).getBoundsInRoot().top
        val bar = top("All Kudos")
        val title = top("ALL KUDOS")
        fun firstCardTopPx() = compose.onAllNodes(allKudosCard("all-1")).fetchSemanticsNodes().firstOrNull()?.boundsInRoot?.top
        val firstCard = firstCardTopPx()

        compose.onNode(allKudosList).performTouchInput { swipeUp() }
        compose.waitForIdle()

        assertEquals(bar, top("All Kudos"))
        assertEquals(title, top("ALL KUDOS"))
        assertNotEquals("the cards did not scroll", firstCard, firstCardTopPx()) // null: scrolled off
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L

        /** Longer than a frame burst: an effect looping on a failure would have asked again by then. */
        const val STAY_MS = 2_000L
    }
}
