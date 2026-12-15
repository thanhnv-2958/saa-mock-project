package com.thanhdnv.saa.ui.shell

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.kudos.AllKudosRoute
import com.thanhdnv.saa.ui.kudos.KudoDetailRoute
import com.thanhdnv.saa.ui.kudos.KudosRoute
import com.thanhdnv.saa.ui.kudos.standards.CommunityStandardsRoute
import com.thanhdnv.saa.ui.kudos.write.WriteKudoRoute

/**
 * The Kudos tab's body in the signed-in shell: the tab itself, or the one sub-screen [kudosNav] has open, innermost first:
 * Community Standards (over Write Kudo) > Write Kudo > the Kudo detail > All Kudos > the tab. The four sub-screens carry
 * their own top bar and no [header]; the bottom bar stays with Kudos selected.
 *
 * Write Kudo's scroll lives here, not in the route, so it survives Community Standards covering the form; it starts at
 * the top on every new open (keyed by [ShellKudosNav.writeKudoOpen]) and is saved across a rotation.
 */
@Composable
internal fun SignedInShellKudosBranch(
    viewModels: ShellTabViewModels,
    language: AppLanguage,
    scrolls: ShellScrollStates,
    errorPopupAllowed: Boolean,
    kudosNav: ShellKudosNav,
    onComingSoon: () -> Unit,
    showToast: (String) -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val writeKudoScroll = rememberSaveable(kudosNav.writeKudoOpen, saver = ScrollState.Saver) { ScrollState(0) }
    when {
        kudosNav.communityStandardsOpen -> CommunityStandardsRoute(onBack = kudosNav.onBack, modifier = modifier)
        kudosNav.writeKudoOpen -> WriteKudoRoute(
            viewModel = viewModels.writeKudo,
            showToast = showToast,
            onComingSoon = onComingSoon,
            onBack = kudosNav.onBack,
            onCommunityStandards = kudosNav.onOpenCommunityStandards,
            onSent = kudosNav.onWriteKudoSent,
            modifier = modifier,
            scrollState = writeKudoScroll,
        )
        kudosNav.kudoDetailId != null -> KudoDetailRoute(
            kudosId = kudosNav.kudoDetailId,
            viewModel = viewModels.kudos,
            errorPopupAllowed = errorPopupAllowed,
            showToast = showToast,
            onComingSoon = onComingSoon,
            onBack = kudosNav.onBack,
            modifier = modifier,
        )
        kudosNav.allKudosOpen -> AllKudosRoute(
            viewModel = viewModels.kudos,
            listState = scrolls.allKudos,
            errorPopupAllowed = errorPopupAllowed,
            showToast = showToast,
            onComingSoon = onComingSoon,
            onOpenKudoDetail = kudosNav.onOpenKudoDetail,
            onBack = kudosNav.onBack,
            modifier = modifier,
        )
        else -> KudosRoute(
            viewModel = viewModels.kudos,
            language = language,
            scrollState = scrolls.kudos,
            errorPopupAllowed = errorPopupAllowed,
            header = header,
            showToast = showToast,
            onComingSoon = onComingSoon,
            onViewAllKudos = kudosNav.onOpenAllKudos,
            onOpenKudoDetail = kudosNav.onOpenKudoDetail,
            onOpenWriteKudo = kudosNav.onOpenWriteKudo,
            modifier = modifier,
        )
    }
}
