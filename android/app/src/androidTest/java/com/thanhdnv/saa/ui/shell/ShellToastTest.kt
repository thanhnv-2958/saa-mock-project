package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.EMAIL
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.LOGIN_TAG
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_PROFILE
import com.thanhdnv.saa.ui.theme.SaaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The shell's one toast (F001 A8, FR-401, BR-007, SM-003): a different text replaces the one showing at once, the same
 * text while it shows is ignored without restarting its time, and nothing queues. The caller fixes the text at request
 * time. The toast stays across tab switches and goes with the shell at sign-out.
 */
@RunWith(AndroidJUnit4::class)
class ShellToastTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    private fun comingSoon() = shell.text(R.string.home_coming_soon_snackbar)

    /** The header's search: not built yet, so it shows "Sắp ra mắt" on every tab. */
    private fun search() = compose.onNodeWithContentDescription(shell.text(R.string.a11y_home_search))

    private fun tapSearch() = search().performClick()

    private lateinit var toast: ShellToast

    /** The toast on its own: its host at the bottom of an empty screen. */
    private fun launchToast() = compose.setContent {
        SaaTheme {
            toast = rememberShellToast()
            Box(Modifier.fillMaxSize()) { toast.Host(Modifier.align(Alignment.BottomCenter)) }
        }
    }

    /** Requests [messages] in order on the main thread, within one frame, as quick taps do. */
    private fun show(vararg messages: String) = compose.runOnUiThread { messages.forEach(toast::show) }

    private fun step(ms: Long = STEP_MS) {
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
    }

    /** Test-clock ms, stepping, until [condition] holds; fails past [limitMs]. */
    private fun msUntil(limitMs: Long, condition: () -> Boolean): Long {
        val start = compose.mainClock.currentTime
        while (!condition()) {
            check(compose.mainClock.currentTime - start < limitMs) { "not within $limitMs ms" }
            step()
        }
        return compose.mainClock.currentTime - start
    }

    private fun gone(text: String) = shell.count(hasText(text)) == 0

    @Test
    fun aDifferentTextReplacesTheShownOneAtOnceAndNothingQueues() {
        launchToast()
        show(ONE)
        shell.waitForNode(hasText(ONE))

        show(TWO)

        msUntil(AT_ONCE_MS) { shell.count(hasText(TWO)) == 1 && gone(ONE) }
        shell.letSnackbarTimeOut(TWO)
        assertTrue("the replaced toast came back", gone(ONE))
    }

    /** The last of several requests in one frame shows; the same text while it shows is ignored, its time runs on. */
    @Test
    fun theShownTextIsIgnoredAndKeepsItsTimeAlsoAfterRequestsInOneFrame() {
        launchToast()
        show(ONE)
        shell.waitForNode(hasText(ONE))

        show(TWO, ONE) // over the shown ONE: TWO replaces it and ONE replaces TWO before either runs
        val requestedAt = compose.mainClock.currentTime
        step(HALF_A_TOAST_MS)
        assertTrue("not ONE alone", shell.count(hasText(ONE)) == 1 && gone(TWO))
        show(ONE) // the text showing: ignored, its time is not restarted

        val total = compose.mainClock.currentTime - requestedAt + msUntil(2 * ONE_TOAST_MS) { gone(ONE) }
        assertTrue("the last request did not stay the one showing: $total ms", total < ONE_TOAST_MS)
        repeat(QUEUE_CHECK_STEPS) {
            step()
            assertTrue("a queued toast followed", gone(ONE) && gone(TWO))
        }
    }

    @Test
    fun threeQuickTapsOnSearchShowOneToast() {
        shell.launch()
        shell.awaitHome()

        // One injection: the three taps land before any toast coroutine runs, so only a synchronous check holds.
        search().performTouchInput { repeat(3) { click() } }

        shell.waitFor { shell.count(hasText(comingSoon())) == 1 }
        shell.letSnackbarTimeOut(comingSoon())
    }

    @Test
    fun aTapInAnotherLanguageReplacesTheShownToastAtOnce() {
        shell.launch()
        shell.awaitHome()
        val vietnamese = comingSoon()
        tapSearch()
        shell.waitForNode(hasText(vietnamese))

        shell.selectLanguage(AppLanguage.JA)
        val japanese = comingSoon()
        shell.waitForNode(hasText(shell.text(R.string.home_awards_title))) // Home is in Japanese now
        compose.onNodeWithText(vietnamese).assertIsDisplayed() // its text was fixed at the tap
        assertEquals(0, shell.count(hasText(japanese)))

        tapSearch()

        msUntil(AT_ONCE_MS) { shell.count(hasText(japanese)) == 1 && gone(vietnamese) }
        shell.letSnackbarTimeOut(japanese)
        assertTrue("the replaced toast came back", gone(vietnamese))
    }

    @Test
    fun theToastStaysAcrossATabSwitch() {
        shell.launch()
        shell.awaitHome()
        tapSearch()
        shell.waitForNode(hasText(comingSoon()))

        shell.tapTab(TAB_PROFILE)

        shell.waitForNode(hasText(EMAIL) and !hasAnyAncestor(isDialog()))
        compose.onNodeWithText(comingSoon()).assertIsDisplayed()
        shell.letSnackbarTimeOut(comingSoon())
    }

    @Test
    fun signOutTakesTheToastAwayAndTheNextSessionStartsWithoutIt() {
        shell.launch()
        shell.awaitHome()
        tapSearch()
        shell.waitForNode(hasText(comingSoon()))

        shell.auth.sessionState.value = AuthSessionState.SignedOut

        shell.waitForNode(hasTestTag(LOGIN_TAG))
        assertEquals(0, shell.count(hasText(comingSoon())))
        shell.auth.sessionState.value = AuthSessionState.SignedIn(EMAIL)
        shell.awaitHome()
        assertEquals(0, shell.count(hasText(comingSoon())))
    }

    private companion object {
        const val ONE = "Toast one"
        const val TWO = "Toast two"
        const val STEP_MS = 100L

        /** Far below the 4 s a toast shows: a replacement that waited for the first one to time out fails. */
        const val AT_ONCE_MS = 1_000L
        const val HALF_A_TOAST_MS = 2_000L

        /** SnackbarDuration.Short (4 s) plus its exit; a toast restarted at HALF_A_TOAST_MS lasts 2 s longer. */
        const val ONE_TOAST_MS = 5_000L
        const val QUEUE_CHECK_STEPS = 10
    }
}
