package com.thanhdnv.saa.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.language.AppLanguage

/**
 * Login screen (design: [iOS] Login 8HGlvYGJWq, 375x812), edge-to-edge and stateless.
 * Hero is pinned at 252 from the top, button + footer are pinned to the bottom so the button never moves when
 * the error line appears (the 98 gap between button and footer is reserved for it).
 */
@Composable
fun LoginScreen(
    state: LoginUiState,
    onLoginClick: () -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LoginBackground()
        LoginHero(Modifier.padding(top = 252.dp))
        LoginHeader(
            language = state.language,
            onLanguageSelected = onLanguageSelected,
            modifier = Modifier.align(Alignment.TopStart),
        )
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LoginButton(isLoading = state.isLoading, onClick = onLoginClick)
            Box(Modifier.fillMaxWidth().height(98.dp)) {
                state.errorText?.let { LoginErrorText(it) }
            }
            LoginFooter()
        }
    }
}

@Composable
private fun LoginErrorText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, top = 12.dp, end = 20.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
    )
}
