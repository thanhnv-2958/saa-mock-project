package com.thanhdnv.saa.ui.shell

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import com.thanhdnv.saa.awards.AwardsViewModel
import com.thanhdnv.saa.home.HomeViewModel
import com.thanhdnv.saa.kudos.KudosViewModel
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.awards.AwardsRoute
import com.thanhdnv.saa.ui.home.HomeRoute
import com.thanhdnv.saa.ui.home.components.HomeTapTarget
import com.thanhdnv.saa.ui.kudos.AllKudosRoute
import com.thanhdnv.saa.ui.kudos.KudosRoute

/** The Activity-scoped ViewModels of the shell's data tabs, handed to [SignedInShellTabBody] as one. */
@Stable
internal class ShellTabViewModels(val home: HomeViewModel, val awards: AwardsViewModel, val kudos: KudosViewModel)

/**
 * The shell's Kudos navigation, handed to [SignedInShellTabBody] as one: [onOpenKudos] opens the tab at the top
 * (FAB "S", ABOUT KUDOS, "Chi tiết"); [onOpenAllKudos] opens the All Kudos sub-screen ("View all Kudos"), shown while
 * [allKudosOpen]; [onCloseAllKudos] is its back (F005 A22, DEC-005).
 */
internal class ShellKudosNav(
    val allKudosOpen: Boolean,
    val onOpenKudos: () -> Unit,
    val onOpenAllKudos: () -> Unit,
    val onCloseAllKudos: () -> Unit,
)

/**
 * The body of [selectedTab] in the signed-in shell, each with the shared [header]: Home, Awards and Kudos pin it above
 * their page, Profile shows it above its body; All Kudos, the Kudos tab's sub-screen, shows instead of the tab while
 * [ShellKudosNav.allKudosOpen], with its own top bar and no header. Home's ABOUT AWARD (first award) and award cards'
 * "Chi tiết" (that award) hand over to Awards through [onOpenAwards]; ABOUT KUDOS and the Kudos "Chi tiết" on Home and
 * on Awards open the Kudos tab, and "View all Kudos" All Kudos, through [kudosNav]; every other target not built yet
 * shows [onComingSoon], and Kudos raises its own messages through [showToast]. Each screen's load-error popup belongs
 * to it, so it only shows while the screen does, and only when [errorPopupAllowed].
 *
 * @param scrolls the shell's per-session scroll positions, one per tab: All Kudos never touches the Kudos one, so the
 *   tab comes back where it was.
 */
@Composable
internal fun SignedInShellTabBody(
    selectedTab: SelectedTab,
    email: String,
    language: AppLanguage,
    viewModels: ShellTabViewModels,
    scrolls: ShellScrollStates,
    errorPopupAllowed: Boolean,
    logoutEnabled: Boolean,
    onLogoutClick: () -> Unit,
    onOpenAwards: (awardId: String?) -> Unit,
    kudosNav: ShellKudosNav,
    onComingSoon: () -> Unit,
    showToast: (String) -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (selectedTab) {
        SelectedTab.Home -> HomeRoute(
            viewModel = viewModels.home,
            language = language,
            scrollState = scrolls.home,
            errorPopupAllowed = errorPopupAllowed,
            onTap = { target ->
                when (target) {
                    HomeTapTarget.AboutAward -> onOpenAwards(null)
                    HomeTapTarget.AboutKudos, HomeTapTarget.KudosDetail, HomeTapTarget.FabKudos ->
                        kudosNav.onOpenKudos()
                    HomeTapTarget.FabPen -> onComingSoon()
                }
            },
            onAwardDetailClick = { card -> onOpenAwards(card.key) },
            header = header,
            modifier = modifier,
        )
        SelectedTab.Awards -> AwardsRoute(
            viewModel = viewModels.awards,
            language = language,
            scrollState = scrolls.awards,
            errorPopupAllowed = errorPopupAllowed,
            header = header,
            onKudosDetailClick = kudosNav.onOpenKudos,
            modifier = modifier,
        )
        SelectedTab.Kudos -> if (kudosNav.allKudosOpen) {
            AllKudosRoute(
                viewModel = viewModels.kudos,
                errorPopupAllowed = errorPopupAllowed,
                showToast = showToast,
                onComingSoon = onComingSoon,
                onBack = kudosNav.onCloseAllKudos,
                modifier = modifier,
            )
        } else {
            KudosRoute(
                viewModel = viewModels.kudos,
                language = language,
                scrollState = scrolls.kudos,
                errorPopupAllowed = errorPopupAllowed,
                header = header,
                showToast = showToast,
                onComingSoon = onComingSoon,
                onViewAllKudos = kudosNav.onOpenAllKudos,
                modifier = modifier,
            )
        }
        SelectedTab.Profile -> Column(modifier) {
            header()
            ProfileScreen(
                email = email,
                onLogoutClick = onLogoutClick,
                modifier = Modifier.weight(1f),
                logoutEnabled = logoutEnabled,
            )
        }
    }
}
