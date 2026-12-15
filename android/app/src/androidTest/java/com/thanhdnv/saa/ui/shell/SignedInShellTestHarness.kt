package com.thanhdnv.saa.ui.shell

import android.content.res.Configuration
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.platform.app.InstrumentationRegistry
import com.thanhdnv.saa.R
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.awards.AwardRecord
import com.thanhdnv.saa.awards.AwardRepository
import com.thanhdnv.saa.awards.AwardsViewModel
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.event.EventRecord
import com.thanhdnv.saa.event.EventRepository
import com.thanhdnv.saa.home.HomeViewModel
import com.thanhdnv.saa.kudos.KudosViewModel
import com.thanhdnv.saa.kudos.write.WriteKudoViewModel
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.language.ProvideAppLocale
import com.thanhdnv.saa.ui.navigation.AppRoot
import com.thanhdnv.saa.ui.navigation.AppRootViewModel
import com.thanhdnv.saa.ui.navigation.FakeSessionAuthRepository
import com.thanhdnv.saa.ui.theme.SaaTheme
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred

internal typealias ActivityComposeRule =
    AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>

/**
 * The real root and signed-in shell in an Activity window, wired as MainActivity wires them, over fake repositories:
 * the session ([auth]), Home's event ([events]) and awards ([awards]), the Awards tab's own awards ([awardsScreen]) and
 * the Kudos tab's reads ([kudos]), heart writes ([kudosHearts]) and the Write Kudo form's backend ([kudosCompose]).
 * While [eventGate] or [awardsScreenGate] is set, those reads stay in flight until it completes. [language] is the app locale, written by the header's selector.
 * [restoration], set before [launch], re-creates the content from its saved state as a rotation does (ViewModels stay).
 */
internal class SignedInShellTestHarness(val compose: ActivityComposeRule) {
    lateinit var auth: FakeSessionAuthRepository
        private set
    val events = ScriptedEventRepository()
    val awards = ScriptedAwardRepository()
    val awardsScreen = ScriptedAwardRepository()
    val kudos = ScriptedKudosRepository()
    val kudosHearts = ScriptedKudosHeartRepository(server = kudos)
    val kudosCompose = FakeKudosComposeRepository()

    @Volatile var eventGate: CompletableDeferred<Unit>? = null
    @Volatile var awardsScreenGate: CompletableDeferred<Unit>? = null
    val loginCompositions = AtomicInteger()
    var language by mutableStateOf(AppLanguage.VN)
    var restoration: StateRestorationTester? = null

    fun launch(initial: AuthSessionState = AuthSessionState.SignedIn(EMAIL), language: AppLanguage = AppLanguage.VN) {
        this.language = language
        auth = FakeSessionAuthRepository(initial)
        val rootViewModel = AppRootViewModel(auth)
        val shellViewModel = SignedInShellViewModel(auth)
        val homeViewModel = HomeViewModel(auth, gatedEvents, awards)
        val awardsViewModel = AwardsViewModel(auth, gatedAwardsScreen)
        val kudosViewModel = KudosViewModel(auth, kudos, kudosHearts)
        val writeKudoViewModel = WriteKudoViewModel(auth, kudosCompose)
        val content = @Composable {
            ProvideAppLocale(this.language) {
                SaaTheme {
                    AppRoot(
                        viewModel = rootViewModel,
                        loginContent = {
                            SideEffect { loginCompositions.incrementAndGet() }
                            Box(Modifier.fillMaxSize().testTag(LOGIN_TAG))
                        },
                        signedInContent = { signedIn ->
                            SignedInShellRoute(
                                email = signedIn.email,
                                showSessionExpired = signedIn.showSessionExpired,
                                language = this.language,
                                onLanguageSelected = { this.language = it },
                                shellViewModel = shellViewModel,
                                homeViewModel = homeViewModel,
                                awardsViewModel = awardsViewModel,
                                kudosViewModel = kudosViewModel,
                                writeKudoViewModel = writeKudoViewModel,
                            )
                        },
                    )
                }
            }
        }
        restoration?.setContent(content) ?: compose.setContent(content)
    }

    private val gatedEvents = object : EventRepository {
        override suspend fun loadEvent(): LoadResult<EventRecord> {
            eventGate?.await()
            return events.loadEvent()
        }
    }

    private val gatedAwardsScreen = object : AwardRepository {
        override suspend fun loadAwards(): LoadResult<List<AwardRecord>> {
            awardsScreenGate?.await()
            return awardsScreen.loadAwards()
        }
    }

    /** The app's own copy in the current [language]. */
    fun text(@StringRes id: Int, vararg args: Any): String {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val configuration = Configuration(context.resources.configuration)
            .apply { setLocale(Locale.forLanguageTag(language.localeTag)) }
        return context.createConfigurationContext(configuration).getString(id, *args)
    }

    /** Picks [target] in the header's language selector, as a user does. */
    fun selectLanguage(target: AppLanguage) {
        val selector = text(R.string.a11y_language_selector, text(languageNameRes(language)))
        compose.onNode(hasContentDescription(selector) and hasClickAction()).performClick()
        compose.onNode(hasContentDescription(text(languageNameRes(target))) and hasClickAction()).performClick()
        waitFor { language == target }
    }

    fun waitFor(condition: () -> Boolean) = compose.waitUntil(TIMEOUT_MS, condition)

    fun waitForNode(matcher: SemanticsMatcher) = waitFor { count(matcher) > 0 }

    fun count(matcher: SemanticsMatcher): Int = compose.onAllNodes(matcher).fetchSemanticsNodes().size

    /** Bottom bar tab by its (English, every language) label. */
    fun tapTab(label: String) = compose.onNode(hasText(label) and hasClickAction()).performClick()

    /** Home has drawn: the hero buttons carry brand labels, the same in every language. */
    fun awaitHome() = waitForNode(hasText(ABOUT_AWARD))

    /** Lets the snackbar [text] time out on the test clock: never doubled, gone within one, none queued behind it. */
    fun letSnackbarTimeOut(text: String) {
        var elapsedMs = 0L
        while (count(hasText(text)) > 0) {
            check(count(hasText(text)) == 1) { "\"$text\" stacked" }
            check(elapsedMs <= ONE_SNACKBAR_MS) { "\"$text\" outlived one snackbar: another was queued behind it" }
            advance()
            elapsedMs += STEP_MS
        }
        repeat(QUEUE_CHECK_STEPS) {
            advance()
            check(count(hasText(text)) == 0) { "a queued \"$text\" followed the first one" }
        }
    }

    /** Finished, or moved to the background: either way Back left the app. */
    fun awaitActivityLeftForeground() {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT_MS
        while (compose.activityRule.scenario.state.isAtLeast(Lifecycle.State.STARTED)) {
            check(SystemClock.uptimeMillis() < deadline) { "Back did not leave the app" }
            SystemClock.sleep(POLL_MS)
        }
    }

    /** Spoken name of [of]; resolved through [text], so it comes out in the current language. */
    @StringRes
    private fun languageNameRes(of: AppLanguage): Int = when (of) {
        AppLanguage.VN -> R.string.a11y_language_option_vn
        AppLanguage.EN -> R.string.a11y_language_option_en
        AppLanguage.JA -> R.string.a11y_language_option_ja
    }

    private fun advance() = compose.mainClock.advanceTimeBy(STEP_MS).also { compose.waitForIdle() }

    companion object {
        const val TIMEOUT_MS = 5_000L
        const val LOGIN_TAG = "login-content"
        const val EMAIL = "sunner@sun-asterisk.com"
        const val ABOUT_AWARD = "ABOUT AWARD"
        const val TAB_HOME = "SAA 2025"
        const val TAB_AWARDS = "Awards"
        const val TAB_KUDOS = "Kudos"
        const val TAB_PROFILE = "Profile"
        private const val POLL_MS = 50L
        private const val STEP_MS = 250L

        /** SnackbarDuration.Short (4 s) plus its enter and exit animations. */
        private const val ONE_SNACKBAR_MS = 5_000L
        private const val QUEUE_CHECK_STEPS = 8
    }
}
