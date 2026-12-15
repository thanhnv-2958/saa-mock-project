package com.thanhdnv.saa

import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.thanhdnv.saa.auth.LoginViewModel
import com.thanhdnv.saa.awards.AwardsViewModel
import com.thanhdnv.saa.home.HomeViewModel
import com.thanhdnv.saa.kudos.KudosViewModel
import com.thanhdnv.saa.kudos.write.WriteKudoViewModel
import com.thanhdnv.saa.language.LanguageViewModel
import com.thanhdnv.saa.language.ProvideAppLocale
import com.thanhdnv.saa.ui.navigation.AppRoot
import com.thanhdnv.saa.ui.navigation.AppRootViewModel
import com.thanhdnv.saa.ui.navigation.LoginRoute
import com.thanhdnv.saa.ui.shell.SignedInShellRoute
import com.thanhdnv.saa.ui.shell.SignedInShellViewModel
import com.thanhdnv.saa.ui.theme.SaaTheme

/**
 * Single Activity. The splash stays up until the stored language and session are known, so the first frame is
 * Login in the saved language (no VN flash) or the signed-in shell on Home (no Login flash). [AppRoot] then follows
 * the session. The ViewModels are Activity-scoped, so Home, Awards and Kudos data and the shell state survive rotation
 * and tab switches.
 */
class MainActivity : ComponentActivity() {
    private val languageViewModel: LanguageViewModel by viewModels { LanguageViewModel.Factory }
    private val rootViewModel: AppRootViewModel by viewModels { AppRootViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition {
            languageViewModel.language.value == null || !rootViewModel.isReady
        }
        super.onCreate(savedInstanceState)
        // The app is always drawn on a dark background, so system bar icons must stay light
        // regardless of the device's light/dark setting.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val language by languageViewModel.language.collectAsStateWithLifecycle()
            // Nothing is drawn before the language is known; the splash covers that moment.
            language?.let { appLanguage ->
                // LocalActivity defaults to an Activity found through LocalContext, which ProvideAppLocale replaces
                // with a non-Activity context; pin it here so the account picker still gets this Activity.
                CompositionLocalProvider(LocalActivity provides this) {
                    ProvideAppLocale(appLanguage) {
                        SaaTheme {
                            AppRoot(
                                viewModel = rootViewModel,
                                loginContent = {
                                    LoginRoute(
                                        language = appLanguage,
                                        onLanguageSelected = languageViewModel::onLanguageSelected,
                                        viewModel = viewModel(factory = LoginViewModel.Factory),
                                    )
                                },
                                signedInContent = { signedIn ->
                                    SignedInShellRoute(
                                        email = signedIn.email,
                                        showSessionExpired = signedIn.showSessionExpired,
                                        language = appLanguage,
                                        onLanguageSelected = languageViewModel::onLanguageSelected,
                                        shellViewModel = viewModel(factory = SignedInShellViewModel.Factory),
                                        homeViewModel = viewModel(factory = HomeViewModel.Factory),
                                        awardsViewModel = viewModel(factory = AwardsViewModel.Factory),
                                        kudosViewModel = viewModel(factory = KudosViewModel.Factory),
                                        writeKudoViewModel = viewModel(factory = WriteKudoViewModel.Factory),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
