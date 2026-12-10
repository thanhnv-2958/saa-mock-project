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
import com.thanhdnv.saa.ui.kudos.KudosRoute

/** The Activity-scoped ViewModels of the shell's data tabs, handed to [SignedInShellTabBody] as one. */
@Stable
internal class ShellTabViewModels(val home: HomeViewModel, val awards: AwardsViewModel, val kudos: KudosViewModel)

/**
 * The body of [selectedTab] in the signed-in shell, each with the shared [header]: Home, Awards and Kudos pin it above
 * their page, Profile shows it above its body. Home's ABOUT AWARD (first award) and award cards' "Chi tiết" (that award)
 * hand over to Awards through [onOpenAwards]; ABOUT KUDOS and the Kudos "Chi tiết" on Home and on Awards go to
 * [onOpenKudos]; every other target not built yet shows [onComingSoon], and Kudos raises its own messages through
 * [showToast]. Each tab's load-error popup belongs to that tab, so it only shows while the tab does, and only when
 * [errorPopupAllowed].
 *
 * @param scrolls the shell's per-session scroll positions, one per tab.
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
    onOpenKudos: () -> Unit,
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
                    HomeTapTarget.AboutKudos, HomeTapTarget.KudosDetail, HomeTapTarget.FabKudos -> onOpenKudos()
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
            onKudosDetailClick = onOpenKudos,
            modifier = modifier,
        )
        SelectedTab.Kudos -> KudosRoute(
            viewModel = viewModels.kudos,
            language = language,
            scrollState = scrolls.kudos,
            errorPopupAllowed = errorPopupAllowed,
            header = header,
            showToast = showToast,
            onComingSoon = onComingSoon,
            modifier = modifier,
        )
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
