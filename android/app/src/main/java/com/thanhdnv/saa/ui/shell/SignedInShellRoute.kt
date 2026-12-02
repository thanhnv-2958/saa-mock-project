package com.thanhdnv.saa.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thanhdnv.saa.R
import com.thanhdnv.saa.home.HomeViewModel
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.home.HomeRoute
import com.thanhdnv.saa.ui.home.components.BottomTab
import com.thanhdnv.saa.ui.home.components.HomeFab
import com.thanhdnv.saa.ui.home.components.ShellBottomBar
import com.thanhdnv.saa.ui.home.components.ShellHeader
import com.thanhdnv.saa.ui.home.components.StatusBarScrim

/**
 * The signed-in shell (F001): the header and bottom bar around Home or the temporary Profile, the FAB (Home only), the
 * "Sắp ra mắt" snackbar for every destination not built yet, and the dialogs, in this order of precedence:
 * session expired > logout confirm > Home's load-error popup. Saa2025 on Home does nothing; Back on Profile goes to
 * Home, and on Home it is left unhandled, so the app exits.
 *
 * @param email and [showSessionExpired] come from the root state, which follows the session.
 * @param shellViewModel and [homeViewModel] are Activity-scoped: tab switches keep Home's data and never reload it.
 */
@Composable
fun SignedInShellRoute(
    email: String,
    showSessionExpired: Boolean,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    shellViewModel: SignedInShellViewModel,
    homeViewModel: HomeViewModel,
) {
    val uiState by shellViewModel.uiState.collectAsStateWithLifecycle()
    val onHome = uiState.selectedTab == SelectedTab.Home
    val homeScroll = rememberScrollState() // hoisted out of the Home tab so its position survives a visit to Profile
    val comingSoon = rememberComingSoonSnackbar()
    val comingSoonText = stringResource(R.string.home_coming_soon_snackbar) // read at tap time: the current language
    val showComingSoon = { comingSoon.show(comingSoonText) }

    // Here, not inside a tab, so the session check runs once per foreground and never on a tab switch.
    LifecycleStartEffect(shellViewModel) {
        shellViewModel.onStarted()
        onStopOrDispose { }
    }
    BackHandler(enabled = !onHome, onBack = shellViewModel::onBackFromProfile)

    val header = @Composable {
        ShellHeader(
            language = language,
            onLanguageSelected = onLanguageSelected,
            onSearchClick = showComingSoon,
            onBellClick = showComingSoon,
            hasUnread = false, // no notification system yet
        )
    }

    Scaffold(
        bottomBar = {
            ShellBottomBar(
                selected = if (onHome) BottomTab.Saa2025 else BottomTab.Profile,
                onTabClick = { tab ->
                    when (tab) {
                        BottomTab.Saa2025 -> shellViewModel.onTabSelected(SelectedTab.Home) // no change when on Home
                        BottomTab.Profile -> shellViewModel.onTabSelected(SelectedTab.Profile)
                        BottomTab.Awards, BottomTab.Kudos -> showComingSoon()
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(comingSoon.hostState) },
        floatingActionButton = {
            // Scaffold keeps the FAB 16 from the end and above the bar; the design has 20 and 32.
            if (onHome) {
                HomeFab(
                    onPenClick = showComingSoon,
                    onKudosClick = showComingSoon,
                    modifier = Modifier.padding(end = FAB_EXTRA_END, bottom = FAB_EXTRA_BOTTOM),
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0), // the header and the bottom bar pad for the system bars
    ) { padding ->
        val body = Modifier.fillMaxSize().padding(padding)
        Box(Modifier.fillMaxSize()) {
            when (uiState.selectedTab) {
                SelectedTab.Home -> HomeRoute(
                    viewModel = homeViewModel,
                    language = language,
                    scrollState = homeScroll,
                    errorPopupAllowed = !showSessionExpired && !uiState.showLogoutConfirm,
                    onTap = { showComingSoon() },
                    onAwardDetailClick = { showComingSoon() },
                    header = header,
                    modifier = body,
                )
                SelectedTab.Profile -> Column(body) {
                    header()
                    ProfileScreen(
                        email = email,
                        onLogoutClick = shellViewModel::onLogoutClick,
                        modifier = Modifier.weight(1f),
                        logoutEnabled = !uiState.isLoggingOut,
                    )
                }
            }
            StatusBarScrim() // content scrolls under the status bar (edge-to-edge): keep the clock legible
        }
    }

    when {
        // A pending logout confirmation is moot once the session is gone.
        showSessionExpired -> SessionExpiredDialog(onOk = shellViewModel::onSessionExpiredOk)
        uiState.showLogoutConfirm -> LogoutConfirmDialog(
            onConfirm = shellViewModel::onLogoutConfirm,
            onDismiss = shellViewModel::onLogoutCancel,
        )
    }
}

/** On top of Scaffold's 16 FAB spacing: 20 from the end and 32 above the bottom bar (design node 6885:9058). */
private val FAB_EXTRA_END = 4.dp
private val FAB_EXTRA_BOTTOM = 16.dp
