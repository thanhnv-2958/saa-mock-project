package com.thanhdnv.saa.ui.navigation

import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thanhdnv.saa.R
import com.thanhdnv.saa.auth.LoginViewModel
import com.thanhdnv.saa.auth.SignInErrorType
import com.thanhdnv.saa.auth.SignInUiState
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.login.LoginScreen
import com.thanhdnv.saa.ui.login.LoginUiState

/**
 * Login entry point: connects [LoginViewModel] and the selected language to the stateless [LoginScreen]. Error types
 * become text here, inside the app locale, so switching language re-renders the current error in the new language.
 * Success needs no navigation call: the session becomes SignedIn and [AppRoot] swaps Login for Home.
 *
 * @param language the language the screen is rendered in (the one `ProvideAppLocale` was given).
 * @param viewModel Activity-scoped; it returns to idle by itself when the session ends.
 */
@Composable
fun LoginRoute(
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    viewModel: LoginViewModel,
    modifier: Modifier = Modifier,
) {
    // The account picker needs the Activity, never LocalContext (a non-Activity context under ProvideAppLocale).
    // LocalActivity is found through LocalContext too, so the host must provide it above ProvideAppLocale.
    val activity = checkNotNull(LocalActivity.current) {
        "LoginRoute needs LocalActivity provided above ProvideAppLocale"
    }
    val signInState by viewModel.uiState.collectAsStateWithLifecycle()
    val errorText = (signInState as? SignInUiState.Error)?.let { stringResource(it.type.messageRes) }

    LoginScreen(
        state = LoginUiState(
            language = language,
            // Success keeps the spinner until Home replaces Login, instead of flashing an idle button that ignores taps.
            isLoading = signInState == SignInUiState.Loading || signInState == SignInUiState.Success,
            errorText = errorText,
        ),
        onLoginClick = { viewModel.onLoginClick(activity) },
        onLanguageSelected = onLanguageSelected,
        modifier = modifier,
    )
}

@get:StringRes
private val SignInErrorType.messageRes: Int
    get() = when (this) {
        SignInErrorType.Network -> R.string.login_error_network
        SignInErrorType.Generic -> R.string.login_error_generic
    }
