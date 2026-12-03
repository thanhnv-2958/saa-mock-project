package com.thanhdnv.saa.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * App root and route guard, without a navigation library: renders exactly one of Login or the signed-in shell from
 * the session. They are never stacked, so Back never crosses from one to the other, and sign-in, logout and the
 * expired-dialog OK need no navigation call: the session changes and the root follows.
 *
 * @param loginContent the Login screen.
 * @param signedInContent the signed-in shell. It stays composed while the session goes from signed in to rejected, so
 * the session-expired dialog ([RootUiState.SignedIn.showSessionExpired]) shows over the tab the user is on.
 */
@Composable
fun AppRoot(
    viewModel: AppRootViewModel,
    loginContent: @Composable () -> Unit,
    signedInContent: @Composable (RootUiState.SignedIn) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    when (val root = uiState) {
        // Hidden behind the splash; a plain background avoids flashing Login before the shell.
        RootUiState.Loading -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        RootUiState.Login -> loginContent()
        is RootUiState.SignedIn -> signedInContent(root)
    }
}
