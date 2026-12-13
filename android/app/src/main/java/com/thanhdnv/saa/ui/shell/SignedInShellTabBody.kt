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
import com.thanhdnv.saa.ui.kudos.KudoDetailRoute
import com.thanhdnv.saa.ui.kudos.KudosRoute

/** The Activity-scoped ViewModels of the shell's data tabs, handed to [SignedInShellTabBody] as one. */
@Stable
internal class ShellTabViewModels(val home: HomeViewModel, val awards: AwardsViewModel, val kudos: KudosViewModel)

/**
 * The shell's Kudos navigation, handed to [SignedInShellTabBody] as one: [onOpenKudos] opens the tab at the top
 * (FAB "S", ABOUT KUDOS, "Chi tiết"); [onOpenAllKudos] opens the All Kudos sub-screen ("View all Kudos"), shown while
 * [allKudosOpen] (F005 A22, DEC-005); [onOpenKudoDetail] opens the Kudo detail of a card over its opener, shown while
 * [kudoDetailId] is set (A27, DEC-007); [onBack] closes the innermost of the two (the sub-screens' top-bar back).
 */
internal class ShellKudosNav(
    val allKudosOpen: Boolean,
    val kudoDetailId: String?,
    val onOpenKudos: () -> Unit,
    val onOpenAllKudos: () -> Unit,
    val onOpenKudoDetail: (kudosId: String) -> Unit,
    val onBack: () -> Unit,
)

/**
 * The body of [selectedTab] in the signed-in shell, each with the shared [header]: Home, Awards and Kudos pin it above
 * their page, Profile shows it above its body; All Kudos, the Kudos tab's sub-screen, shows instead of the tab while
 * [ShellKudosNav.allKudosOpen], and the Kudo detail over either while [ShellKudosNav.kudoDetailId] is set, each with
 * its own top bar and no header. Home's ABOUT AWARD (first award) and award cards'
 * "Chi tiết" (that award) hand over to Awards through [onOpenAwards]; ABOUT KUDOS and the Kudos "Chi tiết" on Home and
 * on Awards open the Kudos tab, "View all Kudos" All Kudos, and a Kudos card its detail, through [kudosNav]; every other target not built yet
 * shows [onComingSoon], and Kudos raises its own messages through [showToast]. Each screen's load-error popup belongs
 * to it, so it only shows while the screen does, and only when [errorPopupAllowed].
 *
 * @param scrolls the shell's per-session scroll positions, one per tab plus the All Kudos list: All Kudos never touches
 *   the Kudos one, and the detail touches neither, so the opener comes back where it was.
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
        SelectedTab.Kudos -> if (kudosNav.kudoDetailId != null) {
            KudoDetailRoute(
                kudosId = kudosNav.kudoDetailId,
                viewModel = viewModels.kudos,
                errorPopupAllowed = errorPopupAllowed,
                showToast = showToast,
                onComingSoon = onComingSoon,
                onBack = kudosNav.onBack,
                modifier = modifier,
            )
        } else if (kudosNav.allKudosOpen) {
            AllKudosRoute(
                viewModel = viewModels.kudos,
                listState = scrolls.allKudos,
                errorPopupAllowed = errorPopupAllowed,
                showToast = showToast,
                onComingSoon = onComingSoon,
                onOpenKudoDetail = kudosNav.onOpenKudoDetail,
                onBack = kudosNav.onBack,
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
                onOpenKudoDetail = kudosNav.onOpenKudoDetail,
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
