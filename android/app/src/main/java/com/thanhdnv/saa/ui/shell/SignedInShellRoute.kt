package com.thanhdnv.saa.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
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
import com.thanhdnv.saa.awards.AwardsViewModel
import com.thanhdnv.saa.home.HomeViewModel
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.home.components.HomeFab
import com.thanhdnv.saa.ui.home.components.ShellBottomBar
import com.thanhdnv.saa.ui.home.components.ShellHeader
import com.thanhdnv.saa.ui.home.components.StatusBarScrim

/**
 * The signed-in shell (F001): the header and bottom bar around Home, Awards or the temporary Profile, the FAB (Home
 * only), the "Sắp ra mắt" snackbar for every destination not built yet, and the dialogs, in this order of precedence:
 * session expired > logout confirm > the shown tab's load-error popup. The selected tab re-tapped does nothing; Back
 * on Awards or Profile goes to Home, and on Home it is left unhandled, so the app exits.
 *
 * @param email and [showSessionExpired] come from the root state, which follows the session.
 * @param shellViewModel, [homeViewModel] and [awardsViewModel] are Activity-scoped: tab switches keep each tab's data
 *   and selection and never reload it.
 */
@Composable
fun SignedInShellRoute(
    email: String,
    showSessionExpired: Boolean,
    language: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    shellViewModel: SignedInShellViewModel,
    homeViewModel: HomeViewModel,
    awardsViewModel: AwardsViewModel,
) {
    val uiState by shellViewModel.uiState.collectAsStateWithLifecycle()
    val onHome = uiState.selectedTab == SelectedTab.Home
    // Hoisted out of the tabs so each position survives a visit to another tab; dropped with the shell at sign-out.
    val homeScroll = rememberScrollState()
    val awardsScroll = rememberScrollState()
    val comingSoon = rememberComingSoonSnackbar()
    val comingSoonText = stringResource(R.string.home_coming_soon_snackbar) // read at tap time: the current language
    val showComingSoon = { comingSoon.show(comingSoonText) }
    // ABOUT AWARD (null: first award) or a card's "Chi tiết" (its id): the award is set before the tab shows.
    val openAwards = { awardId: String? ->
        awardsViewModel.openAt(awardId)
        shellViewModel.onTabSelected(SelectedTab.Awards)
    }

    // Here, not inside a tab, so the session check runs once per foreground and never on a tab switch.
    LifecycleStartEffect(shellViewModel) {
        shellViewModel.onStarted()
        onStopOrDispose { }
    }
    BackHandler(enabled = !onHome, onBack = shellViewModel::onBack)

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
                selected = uiState.selectedTab.bottomTab(),
                onTabClick = { tab ->
                    // The selected tab selects itself again: no change, so Awards keeps its award and position.
                    val destination = tab.destination()
                    if (destination == null) showComingSoon() else shellViewModel.onTabSelected(destination)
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
        Box(Modifier.fillMaxSize()) {
            SignedInShellTabBody(
                selectedTab = uiState.selectedTab,
                email = email,
                language = language,
                homeViewModel = homeViewModel,
                awardsViewModel = awardsViewModel,
                homeScroll = homeScroll,
                awardsScroll = awardsScroll,
                errorPopupAllowed = !showSessionExpired && !uiState.showLogoutConfirm,
                logoutEnabled = !uiState.isLoggingOut,
                onLogoutClick = shellViewModel::onLogoutClick,
                onOpenAwards = openAwards,
                onComingSoon = showComingSoon,
                header = header,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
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
