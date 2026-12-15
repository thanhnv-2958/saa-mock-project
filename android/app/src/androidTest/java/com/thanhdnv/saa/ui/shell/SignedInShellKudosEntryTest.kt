package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.awards.AwardsViewModel
import com.thanhdnv.saa.home.HomeViewModel
import com.thanhdnv.saa.kudos.KudosViewModel
import com.thanhdnv.saa.kudos.write.WriteKudoViewModel
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.language.ProvideAppLocale
import com.thanhdnv.saa.ui.navigation.FakeSessionAuthRepository
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.EMAIL
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.LOGIN_TAG
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_HOME
import com.thanhdnv.saa.ui.theme.SaaTheme
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The shell's entry points (F003 A4/A9, F004 A12) and its per-session scroll holder (F001 A6). The FAB "S", ABOUT KUDOS
 * and the Kudos "Chi tiết" on Home and on Awards call the shell's one open-Kudos action once, never the toast directly
 * (where it lands: SignedInShellKudosTabTest); the FAB pen calls the open-Write-Kudo action once (SignedInShellWriteKudoFromHomeTest).
 * Every destination not built yet shows "Sắp ra mắt" and stays on Home.
 * The scroll positions live as long as the shell: new after sign-out and after the expired OK.
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellKudosEntryTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    private fun comingSoon() = shell.text(R.string.home_coming_soon_snackbar)

    private fun tapDescribed(@StringRes description: Int) =
        compose.onNodeWithContentDescription(shell.text(description)).performClick()

    /** Home's Kudos "Chi tiết": the award cards' "Chi tiết" carry a content description, this one does not. */
    private fun homeKudosDetail() = hasText(shell.text(R.string.home_kudos_detail)) and hasClickAction() and
        SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription)

    private val kudosEntriesOnHome get() = listOf<Pair<String, () -> Unit>>(
        "FAB S" to { tapDescribed(R.string.a11y_home_fab_kudos) },
        "ABOUT KUDOS" to { compose.onNodeWithText("ABOUT KUDOS").performScrollTo().performClick() },
        "Kudos detail" to { compose.onNode(homeKudosDetail()).performScrollTo().performClick() },
    )

    private val openKudos = AtomicInteger()
    private val comingSoonCalls = AtomicInteger()
    private val openWriteKudo = AtomicInteger()
    private val openAwards = AtomicInteger()

    /**
     * [tab] and, on Home, the FAB as the shell draws them, over the harness's fakes, with the shell's actions replaced by
     * counters: which action each entry point calls, apart from what that action then does.
     */
    private fun launchEntryPoints(tab: SelectedTab = SelectedTab.Home) {
        val auth = FakeSessionAuthRepository(AuthSessionState.SignedIn(EMAIL))
        val viewModels = ShellTabViewModels(
            home = HomeViewModel(auth, shell.events, shell.awards),
            awards = AwardsViewModel(auth, shell.awardsScreen),
            kudos = KudosViewModel(auth, shell.kudos, shell.kudosHearts), writeKudo = WriteKudoViewModel(auth, shell.kudosCompose),
        )
        compose.setContent {
            ProvideAppLocale(AppLanguage.VN) {
                SaaTheme {
                    Box(Modifier.fillMaxSize()) {
                        SignedInShellTabBody(
                            selectedTab = tab, email = EMAIL, language = AppLanguage.VN, viewModels = viewModels,
                            scrolls = rememberShellScrollStates(),
                            errorPopupAllowed = true, logoutEnabled = true, onLogoutClick = {},
                            onOpenAwards = { openAwards.incrementAndGet() },
                            kudosNav = ShellKudosNav(false, null, { openKudos.incrementAndGet() }, {}, {}, {}, false, false, {}, {}, {}),
                            onComingSoon = { comingSoonCalls.incrementAndGet() },
                            showToast = {},
                            header = {},
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (tab == SelectedTab.Home) {
                            SignedInShellFab(
                                onOpenWriteKudo = { openWriteKudo.incrementAndGet() },
                                onOpenKudos = { openKudos.incrementAndGet() },
                                modifier = Modifier.align(Alignment.TopEnd), // clear of the targets scrolled to
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun onHomeTheFabSAboutKudosAndKudosDetailEachOpenKudosOnceAndThePenOpensWriteKudo() {
        launchEntryPoints()
        shell.waitForNode(hasText("Top Talent"))

        kudosEntriesOnHome.forEachIndexed { done, (target, tap) ->
            tap()
            compose.waitForIdle()
            assertEquals("$target did not open Kudos once", done + 1, openKudos.get())
        }
        assertEquals("a Kudos entry point showed the toast or opened Write Kudo", 0, comingSoonCalls.get() + openWriteKudo.get())
        assertEquals(0, openAwards.get())
        tapDescribed(R.string.a11y_home_fab_pen)
        compose.waitForIdle()
        assertEquals("the pen opened Write Kudo once, with no toast", 1 to 0, openWriteKudo.get() to comingSoonCalls.get())
        assertEquals("the pen opened Kudos", kudosEntriesOnHome.size, openKudos.get())
    }

    @Test
    fun kudosDetailOnAwardsOpensKudosOnce() {
        launchEntryPoints(SelectedTab.Awards)
        shell.waitForNode(awardHeading("Top Talent"))

        compose.onNode(hasText(shell.text(R.string.home_kudos_detail)) and hasClickAction()).performScrollTo().performClick()

        compose.waitForIdle()
        assertEquals(1, openKudos.get())
        assertEquals(0, comingSoonCalls.get())
    }

    @Test
    fun everyUnbuiltDestinationShowsComingSoonAndStaysOnHome() {
        shell.launch()
        shell.waitForNode(hasText("Top Talent"))
        val taps = listOf<Pair<String, () -> Unit>>(
            "search" to { tapDescribed(R.string.a11y_home_search) },
            "bell" to { // 6dp above the 32dp bell: inside the 48dp touch target Compose grants small clickables.
                compose.onNodeWithContentDescription(shell.text(R.string.a11y_home_notifications))
                    .performTouchInput { click(Offset(centerX, -6.dp.toPx())) }
            },
        )

        shell.tapTab(TAB_HOME) // the selected tab: does nothing
        compose.waitForIdle()
        assertEquals("SAA 2025 on Home", 0, shell.count(hasText(comingSoon())))

        for ((target, tap) in taps) {
            tap()
            runCatching { shell.waitFor { shell.count(hasText(comingSoon())) == 1 } }
                .onFailure { throw AssertionError("$target did not show the toast", it) }
            shell.letSnackbarTimeOut(comingSoon())
            shell.tab(TAB_HOME).assertIsSelected()
            assertEquals("$target reloaded Home", 1, shell.events.calls.get())
        }
    }

    @Test
    fun scrollPositionsAreNewAfterSignOutAndAfterTheExpiredOk() {
        shell.launch()
        val endSession: List<Pair<String, () -> Unit>> = listOf(
            "sign-out" to { shell.auth.sessionState.value = AuthSessionState.SignedOut },
            "expired OK" to {
                shell.auth.sessionState.value = AuthSessionState.Rejected(EMAIL)
                shell.waitForNode(hasText(shell.text(R.string.session_expired_message)))
                compose.onNodeWithText(shell.text(R.string.session_expired_ok)).performClick()
            },
        )

        for ((how, end) in endSession) {
            shell.waitForNode(hasText("Top Talent"))
            compose.onNode(pageScroll).performScrollToNode(hasText(shell.text(R.string.home_kudos_title)))
            assertTrue("Home did not scroll before $how", shell.pageScrollValue() > 0f)

            end()
            shell.waitForNode(hasTestTag(LOGIN_TAG))
            shell.auth.sessionState.value = AuthSessionState.SignedIn(EMAIL)

            shell.waitForNode(hasText("Top Talent"))
            assertEquals("Home kept its position after $how", 0f, shell.pageScrollValue())
        }
    }
}
