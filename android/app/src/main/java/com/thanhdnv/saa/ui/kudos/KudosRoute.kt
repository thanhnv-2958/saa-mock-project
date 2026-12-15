package com.thanhdnv.saa.ui.kudos

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.thanhdnv.saa.R
import com.thanhdnv.saa.kudos.KudosEvent
import com.thanhdnv.saa.kudos.KudosViewModel
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.home.components.LoadErrorDialog
import com.thanhdnv.saa.ui.home.components.PinnedHeaderScreen
import com.thanhdnv.saa.ui.kudos.components.KudosBackground
import com.thanhdnv.saa.ui.kudos.components.KudosBody
import com.thanhdnv.saa.ui.kudos.components.KudosBodyActions
import java.time.ZoneId

/** Fixed, so the Spotlight names sit in the same places on every load and every device (F005 BR-009). */
private const val SPOTLIGHT_LAYOUT_SEED = 2025

/**
 * Kudos tab of the signed-in shell (F005, F006; [iOS] Sun*Kudos fO0Kt19sZZ): asks [KudosViewModel] to load on its first
 * open of the session, maps its state to [KudosBody] in [language] and the device zone under the pinned [header], and
 * shows this tab's load-error popup. Filters, the carousel, hearts, pull-to-refresh, Retry and Close go to the
 * ViewModel; the Spotlight zoom lives here ([SpotlightTransformState]); Copy Link and a failed heart go to [showToast];
 * "View all Kudos" goes to [onViewAllKudos]; the shell owns the header, the scroll state and the toast.
 *
 * @param scrollState hoisted by the shell, so the position survives a visit to another tab.
 * @param errorPopupAllowed false while a dialog that outranks the popup is up (session expired, logout confirm).
 * @param showToast the shell's one toast; the text is resolved here, in the language at that moment.
 * @param onComingSoon "Sắp ra mắt" for every destination not built yet.
 * @param onViewAllKudos opens All Kudos (F005 A22): the shell shows [AllKudosRoute] instead of this route meanwhile.
 * @param onOpenKudoDetail a card body or "Xem chi tiết" (A24, A27): the shell shows [KudoDetailRoute] meanwhile.
 * @param onOpenWriteKudo the send field (F007 A1, FR-116): the shell shows the Write Kudo form meanwhile.
 */
@Composable
fun KudosRoute(
    viewModel: KudosViewModel,
    language: AppLanguage,
    scrollState: ScrollState,
    errorPopupAllowed: Boolean,
    header: @Composable () -> Unit,
    showToast: (String) -> Unit,
    onComingSoon: () -> Unit,
    onViewAllKudos: () -> Unit,
    onOpenKudoDetail: (kudosId: String) -> Unit,
    onOpenWriteKudo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val zone = ZoneId.systemDefault() // BR-004: the device's local time
    val screen = remember(state, language, zone) { KudosUiMapper.toUi(state, language, zone, SPOTLIGHT_LAYOUT_SEED) }
    val transform = rememberSpotlightTransformState()
    val currentShowToast by rememberUpdatedState(showToast)
    val currentComingSoon by rememberUpdatedState(onComingSoon)
    val currentViewAllKudos by rememberUpdatedState(onViewAllKudos)
    val currentOpenKudoDetail by rememberUpdatedState(onOpenKudoDetail)
    val currentOpenWriteKudo by rememberUpdatedState(onOpenWriteKudo)
    val linkCopied by rememberUpdatedState(stringResource(R.string.kudos_link_copied_toast))
    val heartFailed by rememberUpdatedState(stringResource(R.string.kudos_heart_error_toast))
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val actions = remember(viewModel, transform, clipboard, scope) {
        KudosBodyActions(
            onHighlightPageChanged = viewModel::onHighlightPageChanged,
            onHashtagSelected = viewModel::onHashtagSelected,
            onDepartmentSelected = viewModel::onDepartmentSelected,
            onCardHashtagTap = viewModel::onCardHashtagTap,
            onHeartTap = viewModel::onHeartTap,
            onCopyLink = { kudosId -> copyShareLink(kudosId, clipboard, scope) { currentShowToast(linkCopied) } },
            onSpotlightTransform = transform::onTransform,
            onSpotlightDoubleTap = transform::onDoubleTap,
            onComingSoon = { currentComingSoon() },
            onViewAllKudos = { currentViewAllKudos() },
            onOpenKudoDetail = { kudosId -> currentOpenKudoDetail(kudosId) },
            onOpenWriteKudo = { currentOpenWriteKudo() },
        )
    }

    LaunchedEffect(viewModel) { viewModel.onOpened() }
    // One-shot: a heart error raised while the app is in the background waits for the next start instead of timing
    // out unseen; one raised while another tab shows waits in the ViewModel until this tab is back.
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    KudosEvent.HeartFailed -> currentShowToast(heartFailed)
                    KudosEvent.AllKudosPageFailed -> Unit // only AllKudosRoute shows it; none after leaving All Kudos
                }
            }
        }
    }

    PinnedHeaderScreen(
        scrollState = scrollState,
        isRefreshing = screen.isRefreshing,
        onRefresh = viewModel::onPullToRefresh,
        header = header,
        background = { KudosBackground() },
        modifier = modifier,
    ) {
        Spacer(Modifier.height(40.dp)) // design: 40 between the header and the KUDOS banner
        KudosBody(screen, transform.ui, actions)
    }

    if (errorPopupAllowed && state.showErrorPopup) {
        LoadErrorDialog(onClose = viewModel::onErrorClose, onRetry = viewModel::onErrorRetry)
    }
}
