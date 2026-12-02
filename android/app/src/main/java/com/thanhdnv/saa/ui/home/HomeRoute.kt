package com.thanhdnv.saa.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Home entry point: connects [HomeViewModel] to the screen and its dialogs, and asks the server about the session
 * on every lifecycle START (first show, and each return to the foreground).
 *
 * @param email and [showSessionExpired] come from the root state, which follows the session.
 */
@Composable
fun HomeRoute(email: String, showSessionExpired: Boolean, viewModel: HomeViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleStartEffect(viewModel) {
        viewModel.onStarted()
        onStopOrDispose { }
    }

    HomeScreen(email = email, onLogoutClick = viewModel::onLogoutClick, logoutEnabled = !uiState.isLoggingOut)

    when {
        // The expired dialog wins: a pending logout confirmation is moot once the session is gone.
        showSessionExpired -> SessionExpiredDialog(onOk = viewModel::onSessionExpiredOk)
        uiState.showLogoutConfirm -> LogoutConfirmDialog(
            onConfirm = viewModel::onLogoutConfirm,
            onDismiss = viewModel::onLogoutCancel,
        )
    }
}
