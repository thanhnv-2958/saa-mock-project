package com.thanhdnv.saa.ui.kudos

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.test.platform.app.InstrumentationRegistry
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.kudos.KudosViewModel
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.language.ProvideAppLocale
import com.thanhdnv.saa.ui.navigation.FakeSessionAuthRepository
import com.thanhdnv.saa.ui.shell.ActivityComposeRule
import com.thanhdnv.saa.ui.shell.ScriptedKudosHeartRepository
import com.thanhdnv.saa.ui.shell.ScriptedKudosRepository
import com.thanhdnv.saa.ui.shell.kudosLoaded
import com.thanhdnv.saa.ui.shell.rememberShellToast
import com.thanhdnv.saa.ui.theme.SaaTheme
import java.util.Locale

/**
 * [KudosRoute] on its own in an Activity window, in VN, over the shell tests' Kudos fakes, with the shell's real toast at
 * the bottom and no header: what the route itself wires (clipboard, toast, gestures, scroll).
 */
internal class KudosRouteTestHost(val compose: ActivityComposeRule) {
    val kudos = ScriptedKudosRepository()
    val hearts = ScriptedKudosHeartRepository()
    lateinit var viewModel: KudosViewModel
        private set
    lateinit var scroll: ScrollState
        private set

    /** Composes the route and waits until its cards are on screen. */
    fun launch() {
        viewModel = KudosViewModel(FakeSessionAuthRepository(AuthSessionState.SignedIn(EMAIL)), kudos, hearts)
        compose.setContent {
            ProvideAppLocale(AppLanguage.VN) {
                SaaTheme {
                    val toast = rememberShellToast()
                    scroll = rememberScrollState()
                    Box(Modifier.fillMaxSize()) {
                        KudosRoute(
                            viewModel = viewModel,
                            language = AppLanguage.VN,
                            scrollState = scroll,
                            errorPopupAllowed = true,
                            header = {},
                            showToast = toast::show,
                            onComingSoon = {},
                            onViewAllKudos = {},
                            onOpenKudoDetail = {},
                            onOpenWriteKudo = {},
                            modifier = Modifier.fillMaxSize(),
                        )
                        toast.Host(Modifier.align(Alignment.BottomCenter))
                    }
                }
            }
        }
        waitForNode(kudosLoaded)
    }

    /** The app's VN copy. */
    fun text(@StringRes id: Int, vararg args: Any): String {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val configuration = Configuration(context.resources.configuration)
            .apply { setLocale(Locale.forLanguageTag(AppLanguage.VN.localeTag)) }
        return context.createConfigurationContext(configuration).getString(id, *args)
    }

    fun waitForNode(matcher: SemanticsMatcher) =
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }

    fun waitForText(text: String) = waitForNode(hasText(text))

    private companion object {
        const val TIMEOUT_MS = 5_000L
        const val EMAIL = "sunner@example.invalid"
    }
}
