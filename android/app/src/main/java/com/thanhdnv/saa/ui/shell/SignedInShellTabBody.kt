package com.thanhdnv.saa.ui.shell

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import com.thanhdnv.saa.awards.AwardsViewModel
import com.thanhdnv.saa.home.HomeViewModel
import com.thanhdnv.saa.kudos.KudosViewModel
import com.thanhdnv.saa.kudos.write.WriteKudoViewModel
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.awards.AwardsRoute
import com.thanhdnv.saa.ui.home.HomeRoute
import com.thanhdnv.saa.ui.home.components.HomeTapTarget

/** The Activity-scoped ViewModels of the shell's data tabs, handed to [SignedInShellTabBody] as one. */
@Stable
internal class ShellTabViewModels(
    val home: HomeViewModel,
    val awards: AwardsViewModel,
    val kudos: KudosViewModel,
    val writeKudo: WriteKudoViewModel,
)

/**
 * The shell's Kudos navigation, handed to [SignedInShellTabBody] as one: [onOpenKudos] opens the tab at the top
 * (FAB "S", ABOUT KUDOS, "Chi tiết"); [onOpenAllKudos] opens the All Kudos sub-screen ("View all Kudos"), shown while
 * [allKudosOpen] (F005 A22, DEC-005); [onOpenKudoDetail] opens the Kudo detail of a card over its opener, shown while
 * [kudoDetailId] is set (A27, DEC-007); [onBack] closes the innermost sub-screen (the sub-screens' top-bar back).
 * [onOpenWriteKudo] opens the Write Kudo form (F007 A1), shown while [writeKudoOpen]; [onOpenCommunityStandards] opens
 * Community Standards over it, shown while [communityStandardsOpen]; [onWriteKudoSent] closes the form after a send
 * (the number of images that failed to upload), shows the toast and refreshes Kudos.
 */
internal class ShellKudosNav(
    val allKudosOpen: Boolean,
    val kudoDetailId: String?,
    val onOpenKudos: () -> Unit,
    val onOpenAllKudos: () -> Unit,
    val onOpenKudoDetail: (kudosId: String) -> Unit,
    val onBack: () -> Unit,
    val writeKudoOpen: Boolean,
    val communityStandardsOpen: Boolean,
    val onOpenWriteKudo: () -> Unit,
    val onOpenCommunityStandards: () -> Unit,
    val onWriteKudoSent: (failedImages: Int) -> Unit,
)

/**
 * The body of [selectedTab] in the signed-in shell, each with the shared [header]: Home, Awards and Kudos pin it above
 * their page, Profile shows it above its body; the Kudos tab's sub-screens (All Kudos, the Kudo detail, Write Kudo and
 * Community Standards) show instead of the tab, each with its own top bar and no header: see [SignedInShellKudosBranch]. Home's ABOUT AWARD (first award) and award cards'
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
        SelectedTab.Kudos -> SignedInShellKudosBranch(
            viewModels = viewModels,
            language = language,
            scrolls = scrolls,
            errorPopupAllowed = errorPopupAllowed,
            kudosNav = kudosNav,
            onComingSoon = onComingSoon,
            showToast = showToast,
            header = header,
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
