package com.thanhdnv.saa.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.thanhdnv.saa.ui.home.HomeRoute
import com.thanhdnv.saa.ui.home.HomeViewModel

/**
 * App root and route guard, without a navigation library: renders exactly one of Login or Home from the session.
 * They are never stacked, so Back from either leaves the app, and sign-in, logout and the expired-dialog OK need no
 * navigation call: the session changes and the root follows.
 *
 * @param loginContent the Login screen (phase 07 plugs in its LoginRoute here).
 * @param homeViewModelFactory creates Home's ViewModel; the default reads the app container.
 */
@Composable
fun AppRoot(
    viewModel: AppRootViewModel,
    loginContent: @Composable () -> Unit,
    homeViewModelFactory: ViewModelProvider.Factory = HomeViewModel.Factory,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    when (val root = uiState) {
        // Normally hidden behind the splash (phase 07); a plain background avoids flashing Login before Home.
        RootUiState.Loading -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        RootUiState.Login -> loginContent()
        is RootUiState.Home -> HomeRoute(
            email = root.email,
            showSessionExpired = root.showSessionExpired,
            viewModel = viewModel(factory = homeViewModelFactory),
        )
    }
}
