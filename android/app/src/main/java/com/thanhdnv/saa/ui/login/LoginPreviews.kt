package com.thanhdnv.saa.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.theme.SaaTheme

private const val DESIGN_W = 375
private const val DESIGN_H = 812

@Preview(name = "Login - idle", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun LoginIdlePreview() = SaaTheme {
    LoginScreen(LoginUiState(AppLanguage.VN, isLoading = false, errorText = null), {}, {})
}

@Preview(name = "Login - loading", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun LoginLoadingPreview() = SaaTheme {
    LoginScreen(LoginUiState(AppLanguage.VN, isLoading = true, errorText = null), {}, {})
}

@Preview(name = "Login - error", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun LoginErrorPreview() = SaaTheme {
    LoginScreen(LoginUiState(AppLanguage.VN, isLoading = false, errorText = stringResource(R.string.login_error_network)), {}, {})
}

@Preview(name = "Login - English", widthDp = DESIGN_W, heightDp = DESIGN_H)
@Composable
private fun LoginEnglishPreview() = SaaTheme {
    LoginScreen(LoginUiState(AppLanguage.EN, isLoading = false, errorText = null), {}, {})
}

@Preview(name = "Language menu - open", widthDp = DESIGN_W, heightDp = 240)
@Composable
private fun LanguageMenuOpenPreview() = SaaTheme {
    Box(Modifier.width(DESIGN_W.dp).height(240.dp).background(MaterialTheme.colorScheme.background)) {
        LanguageSelector(AppLanguage.VN, onSelected = {}, initiallyExpanded = true)
    }
}
