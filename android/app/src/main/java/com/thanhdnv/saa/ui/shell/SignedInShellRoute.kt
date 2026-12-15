package com.thanhdnv.saa.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thanhdnv.saa.R
import com.thanhdnv.saa.awards.AwardsViewModel
import com.thanhdnv.saa.home.HomeViewModel
import com.thanhdnv.saa.kudos.KudosViewModel
import com.thanhdnv.saa.kudos.write.WriteKudoViewModel
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.home.components.HomeFab
import com.thanhdnv.saa.ui.home.components.ShellBottomBar
import com.thanhdnv.saa.ui.home.components.ShellHeader
import com.thanhdnv.saa.ui.home.components.StatusBarScrim

/**
 * The signed-in shell (F001): the header and bottom bar around Home, Awards, Kudos or the temporary Profile, the FAB
 * (Home only), the one toast ("Sắp ra mắt" for every destination not built yet, and the Kudos messages), and the
 * dialogs, in this order of precedence: session expired > logout confirm > the shown screen's load-error popup.
 * All Kudos (F005 A22) shows over the Kudos tab, without the header: its back, Back and a re-tap of Kudos close it,
 * another tab leaves it. The Kudo detail (A27) shows over the tab or over All Kudos, also without the header: its back and
 * Back return to the opener where it was, a re-tap of Kudos goes to the tab, another tab leaves both. Write Kudo (F007) and
 * Community Standards over it show likewise without the header: while a Kudos is being sent Back and every tab are ignored
 * (see [ShellKudosNavigation]). The form also opens from Home's FAB pen; Back or Huỷ there return to Home. Otherwise the selected tab re-tapped does nothing; Back on Awards, Kudos or Profile goes to
 * Home, and on Home it is left unhandled, so the app exits.
 *
 * @param email and [showSessionExpired] come from the root state, which follows the session.
 * @param shellViewModel, [homeViewModel], [awardsViewModel], [kudosViewModel] and [writeKudoViewModel] are Activity-scoped: tab switches keep
 *   each tab's data and selection and never reload it.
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
    kudosViewModel: KudosViewModel,
    writeKudoViewModel: WriteKudoViewModel,
) {
    val uiState by shellViewModel.uiState.collectAsStateWithLifecycle()
    val onHome = uiState.selectedTab == SelectedTab.Home
    // Both live as long as the shell: they survive tab switches and go at sign-out and at the expired OK.
    val scrolls = rememberShellScrollStates()
    val toast = rememberShellToast()
    val comingSoonText = stringResource(R.string.home_coming_soon_snackbar) // read at tap time: the current language
    val showComingSoon = { toast.show(comingSoonText) }
    val viewModels = remember(homeViewModel, awardsViewModel, kudosViewModel, writeKudoViewModel) {
        ShellTabViewModels(homeViewModel, awardsViewModel, kudosViewModel, writeKudoViewModel)
    }
    val kudosNavigation = rememberShellKudosNavigation(shellViewModel, kudosViewModel, writeKudoViewModel, scrolls, toast)
    // ABOUT AWARD (null: first award) or a card's "Chi tiết" (its id): the award is set before the tab shows.
    val openAwards = { awardId: String? ->
        awardsViewModel.openAt(awardId)
        kudosNavigation.selectTab(SelectedTab.Awards)
    }

    // Here, not inside a tab, so the session check runs once per foreground and never on a tab switch.
    LifecycleStartEffect(shellViewModel) {
        shellViewModel.onStarted()
        onStopOrDispose { }
    }
    BackHandler(enabled = !onHome, onBack = kudosNavigation::back)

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
                // The selected tab selects itself again: no change, so each tab keeps its selection and position.
                onTabClick = { tab -> kudosNavigation.selectTab(tab.destination()) },
            )
        },
        snackbarHost = { toast.Host() },
        floatingActionButton = {
            if (onHome) {
                SignedInShellFab(onOpenWriteKudo = kudosNavigation::openWriteKudo, onOpenKudos = kudosNavigation::openKudos)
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
                viewModels = viewModels,
                scrolls = scrolls,
                errorPopupAllowed = !showSessionExpired && !uiState.showLogoutConfirm,
                logoutEnabled = !uiState.isLoggingOut,
                onLogoutClick = shellViewModel::onLogoutClick,
                onOpenAwards = openAwards,
                kudosNav = ShellKudosNav(
                    uiState.allKudosOpen,
                    uiState.kudoDetailId,
                    kudosNavigation::openKudos,
                    kudosNavigation::openAllKudos,
                    kudosNavigation::openKudoDetail,
                    kudosNavigation::back,
                    uiState.writeKudoOpen,
                    uiState.communityStandardsOpen,
                    kudosNavigation::openWriteKudo,
                    shellViewModel::onOpenCommunityStandards,
                    kudosNavigation::onWriteKudoSent,
                ),
                onComingSoon = showComingSoon,
                showToast = toast::show,
                header = header,
                // The padding is the bottom bar plus the navigation bar: consumed, so a screen's imePadding() adds only the
                // keyboard height above that (else the keyboard leaves a bar-high gap under the content).
                modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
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

/** Home's FAB in the shell: the pen opens Write Kudo ([onOpenWriteKudo]); "S" opens Kudos ([onOpenKudos]). */
@Composable
internal fun SignedInShellFab(onOpenWriteKudo: () -> Unit, onOpenKudos: () -> Unit, modifier: Modifier = Modifier) {
    // Scaffold keeps the FAB 16 from the end and above the bar; the design has 20 and 32.
    HomeFab(
        onPenClick = onOpenWriteKudo,
        onKudosClick = onOpenKudos,
        modifier = modifier.padding(end = FAB_EXTRA_END, bottom = FAB_EXTRA_BOTTOM),
    )
}

/** On top of Scaffold's 16 FAB spacing: 20 from the end and 32 above the bottom bar (design node 6885:9058). */
private val FAB_EXTRA_END = 4.dp
private val FAB_EXTRA_BOTTOM = 16.dp
