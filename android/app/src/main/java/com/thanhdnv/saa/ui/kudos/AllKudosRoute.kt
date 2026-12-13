package com.thanhdnv.saa.ui.kudos

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.thanhdnv.saa.R
import com.thanhdnv.saa.kudos.KudosEvent
import com.thanhdnv.saa.kudos.KudosViewModel
import com.thanhdnv.saa.ui.home.components.LoadErrorDialog
import com.thanhdnv.saa.ui.kudos.components.AllKudosActions
import com.thanhdnv.saa.ui.kudos.components.AllKudosScreen
import com.thanhdnv.saa.ui.kudos.components.KudosBlockUi
import java.time.ZoneId

/**
 * The All Kudos screen (F005 A21; [iOS] Sun*Kudos_All Kudos j_a2GQWKDJ), a sub-screen of the Kudos tab that the shell
 * shows instead of [KudosRoute] while it is open, without its header. It never loads on its own: the "View all Kudos"
 * tap already asked for page 1 (A19), so a rotation reloads nothing. It maps the list to [AllKudosScreen] in the device
 * zone, asks for the next page as the list nears its end, shows its own load-error popup, and routes the rest: pull,
 * hearts (shared with the tab, FR-277), Retry and Close to [KudosViewModel]; Copy Link, a failed heart and a failed
 * later page (FR-274) to [showToast]; every card target not built yet to [onComingSoon] (FR-278); a card body or "Xem chi tiết" to [onOpenKudoDetail]
 * (A24); its back to [onBack].
 *
 * The list position is saved, so it survives a rotation; a new open composes a new route, at the top (FR-271).
 *
 * @param errorPopupAllowed false while a dialog that outranks the popup is up (session expired, logout confirm).
 */
@Composable
fun AllKudosRoute(
    viewModel: KudosViewModel,
    listState: LazyListState,
    errorPopupAllowed: Boolean,
    showToast: (String) -> Unit,
    onComingSoon: () -> Unit,
    onOpenKudoDetail: (kudosId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val zone = ZoneId.systemDefault() // BR-004: the device's local time
    val screen = remember(state, zone) { AllKudosUiMapper.toUi(state, zone) }
    val currentShowToast by rememberUpdatedState(showToast)
    val currentComingSoon by rememberUpdatedState(onComingSoon)
    val currentOpenKudoDetail by rememberUpdatedState(onOpenKudoDetail)
    val currentBack by rememberUpdatedState(onBack)
    val linkCopied by rememberUpdatedState(stringResource(R.string.kudos_link_copied_toast))
    val heartFailed by rememberUpdatedState(stringResource(R.string.kudos_heart_error_toast))
    val pageFailed by rememberUpdatedState(stringResource(R.string.home_load_error_message))
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val actions = remember(viewModel, clipboard, scope) {
        AllKudosActions(
            onBack = { currentBack() },
            onRefresh = viewModel::onAllKudosPullToRefresh,
            onHeartTap = viewModel::onHeartTap,
            onCopyLink = { kudosId -> copyShareLink(kudosId, clipboard, scope) { currentShowToast(linkCopied) } },
            onComingSoon = { currentComingSoon() },
            onOpenKudoDetail = { kudosId -> currentOpenKudoDetail(kudosId) },
        )
    }

    // One-shot, like the Kudos tab: an error raised while the app is in the background waits for the next start. Only
    // this route shows a failed page; the tab ignores it, and leaving drops the page in flight (onAllKudosClosed).
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    KudosEvent.HeartFailed -> currentShowToast(heartFailed)
                    // The same text already showing: the shell drops it.
                    KudosEvent.AllKudosPageFailed -> currentShowToast(pageFailed)
                }
            }
        }
    }

    val cardCount = (screen.list as? KudosBlockUi.Content)?.value?.cards?.size ?: 0
    AllKudosLoadMoreEffect(listState, cardCount, viewModel::onAllKudosLoadMore)
    AllKudosScreen(screen, listState, actions, modifier)

    if (errorPopupAllowed && state.showAllKudosErrorPopup) {
        LoadErrorDialog(onClose = viewModel::onAllKudosErrorClose, onRetry = viewModel::onAllKudosErrorRetry)
    }
}
