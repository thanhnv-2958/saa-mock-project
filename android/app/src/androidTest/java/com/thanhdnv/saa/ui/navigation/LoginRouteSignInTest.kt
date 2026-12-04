package com.thanhdnv.saa.ui.navigation

import android.content.Context
import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.auth.AuthRepository
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.auth.GoogleIdTokenProvider
import com.thanhdnv.saa.auth.LoginViewModel
import com.thanhdnv.saa.auth.SignInErrorType
import com.thanhdnv.saa.auth.SignInResult
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.language.ProvideAppLocale
import com.thanhdnv.saa.ui.theme.SaaTheme
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** LoginRoute in a real Activity under the app locale: the picker gets the Activity, errors follow the language. */
@RunWith(AndroidJUnit4::class)
class LoginRouteSignInTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val provider = RecordingIdTokenProvider()
    private val repository = FailingAuthRepository()
    private val language = mutableStateOf(AppLanguage.JA)

    private fun launch() {
        val viewModel = LoginViewModel(provider, repository) { true }
        compose.setContent {
            // Same host structure as MainActivity: the Activity is pinned before the locale replaces LocalContext.
            CompositionLocalProvider(LocalActivity provides compose.activity) {
                ProvideAppLocale(language.value) {
                    SaaTheme {
                        LoginRoute(language.value, onLanguageSelected = { language.value = it }, viewModel = viewModel)
                    }
                }
            }
        }
    }

    private fun tapLogin() = compose.onNodeWithText(LOGIN_LABEL).performClick()

    private fun awaitText(text: String) =
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    /** The string as the given language renders it, independent of the device locale. */
    private fun text(@StringRes id: Int, language: AppLanguage): String {
        val configuration = Configuration(compose.activity.resources.configuration)
            .apply { setLocale(Locale.forLanguageTag(language.localeTag)) }
        return compose.activity.createConfigurationContext(configuration).getString(id)
    }

    @Test
    fun tapGivesThePickerTheHostActivityAndTheErrorFollowsTheLanguage() {
        repository.result = SignInResult.Failure(SignInErrorType.Network)
        launch()

        tapLogin()
        awaitText(text(R.string.login_error_network, AppLanguage.JA))
        assertSame(compose.activity, provider.lastContext.get())

        compose.runOnIdle { language.value = AppLanguage.EN }
        awaitText(text(R.string.login_error_network, AppLanguage.EN))
        compose.onNodeWithText(text(R.string.login_error_network, AppLanguage.JA)).assertDoesNotExist()
    }

    @Test
    fun eachErrorTypeShowsItsOwnLine() {
        launch()
        listOf(
            SignInErrorType.Network to R.string.login_error_network,
            SignInErrorType.Generic to R.string.login_error_generic,
        ).forEach { (type, message) ->
            repository.result = SignInResult.Failure(type)
            tapLogin()
            awaitText(text(message, AppLanguage.JA))
            compose.onNodeWithText(text(message, AppLanguage.JA)).assertIsDisplayed()
        }
    }

    private class RecordingIdTokenProvider : GoogleIdTokenProvider {
        val lastContext = AtomicReference<Context?>()

        override suspend fun getIdToken(activityContext: Context, hashedNonce: String): String {
            lastContext.set(activityContext)
            return "google-id-token"
        }

        override suspend fun clearCredentialState() = Unit
    }

    /** Answers every exchange with [result]; the session never changes. */
    private class FailingAuthRepository : AuthRepository {
        @Volatile
        var result: SignInResult = SignInResult.Failure(SignInErrorType.Generic)

        override val sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.SignedOut)

        override suspend fun signInWithGoogle(idToken: String, rawNonce: String): SignInResult = result

        override suspend fun validateSession() = Unit

        override suspend fun awaitSessionReady() = true

        override suspend fun signOut() = Unit

        override suspend fun acknowledgeSessionRejection() = Unit
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
        const val LOGIN_LABEL = "LOGIN With Google"
    }
}
