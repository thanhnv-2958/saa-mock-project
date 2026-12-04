package com.thanhdnv.saa.ui.shell

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.thanhdnv.saa.awards.AwardsViewModel
import com.thanhdnv.saa.home.HomeViewModel
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.awards.AwardsRoute
import com.thanhdnv.saa.ui.home.HomeRoute
import com.thanhdnv.saa.ui.home.components.HomeTapTarget

/**
 * The body of [selectedTab] in the signed-in shell, each with the shared [header]: Home and Awards pin it above their
 * page, Profile shows it above its body. Home's ABOUT AWARD (first award) and award cards' "Chi tiết" (that award) hand
 * over to Awards through [onOpenAwards]; every other target not built yet shows [onComingSoon]. Each tab's load-error
 * popup belongs to that tab, so it only shows while the tab does, and only when [errorPopupAllowed].
 */
@Composable
internal fun SignedInShellTabBody(
    selectedTab: SelectedTab,
    email: String,
    language: AppLanguage,
    homeViewModel: HomeViewModel,
    awardsViewModel: AwardsViewModel,
    homeScroll: ScrollState,
    awardsScroll: ScrollState,
    errorPopupAllowed: Boolean,
    logoutEnabled: Boolean,
    onLogoutClick: () -> Unit,
    onOpenAwards: (awardId: String?) -> Unit,
    onComingSoon: () -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (selectedTab) {
        SelectedTab.Home -> HomeRoute(
            viewModel = homeViewModel,
            language = language,
            scrollState = homeScroll,
            errorPopupAllowed = errorPopupAllowed,
            onTap = { target -> if (target == HomeTapTarget.AboutAward) onOpenAwards(null) else onComingSoon() },
            onAwardDetailClick = { card -> onOpenAwards(card.key) },
            header = header,
            modifier = modifier,
        )
        SelectedTab.Awards -> AwardsRoute(
            viewModel = awardsViewModel,
            language = language,
            scrollState = awardsScroll,
            errorPopupAllowed = errorPopupAllowed,
            header = header,
            onKudosDetailClick = onComingSoon,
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
