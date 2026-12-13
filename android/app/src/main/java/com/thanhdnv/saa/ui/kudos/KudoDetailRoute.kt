package com.thanhdnv.saa.ui.kudos

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.thanhdnv.saa.kudos.image.KudosStorageImage
import com.thanhdnv.saa.ui.home.components.LoadErrorDialog
import com.thanhdnv.saa.ui.kudos.components.KudoDetailActions
import com.thanhdnv.saa.ui.kudos.components.KudoDetailScreen
import java.time.ZoneId

/**
 * The Kudo detail screen (F005 A24..A27; [iOS] Sun*Kudos_Kudo detail IzYIL5Q1mp), a sub-screen of the Kudos tab that the
 * shell shows instead of the tab or All Kudos while it is open, without the shell header. It never loads on its own: the
 * card tap already asked for the Kudos (A24, BR-014), so a rotation reloads nothing. It maps [KudosViewModel]'s detail
 * block to [KudoDetailScreen] in the device zone with the Storage images drawn by [KudosStorageImage], shows its own
 * load-error popup, and routes the rest: pull, hearts (shared with the tab and All Kudos, FR-286), Retry and Close to
 * [KudosViewModel]; Copy Link and a failed heart to [showToast]; sender, receiver and hashtag to [onComingSoon] (FR-287);
 * its back to [onBack].
 *
 * The scroll position is saved, so it survives a rotation; a new open composes a new route, at the top.
 *
 * @param kudosId the Kudos asked for: only that one is ever drawn (the mapper shows the spinner for any other).
 * @param errorPopupAllowed false while a dialog that outranks the popup is up (session expired, logout confirm).
 */
@Composable
fun KudoDetailRoute(
    kudosId: String,
    viewModel: KudosViewModel,
    errorPopupAllowed: Boolean,
    showToast: (String) -> Unit,
    onComingSoon: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val zone = ZoneId.systemDefault() // BR-004: the device's local time
    val screen = remember(state, zone, kudosId) { KudoDetailUiMapper.toUi(state, zone, kudosId) }
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    val currentShowToast by rememberUpdatedState(showToast)
    val currentComingSoon by rememberUpdatedState(onComingSoon)
    val currentBack by rememberUpdatedState(onBack)
    val linkCopied by rememberUpdatedState(stringResource(R.string.kudos_link_copied_toast))
    val heartFailed by rememberUpdatedState(stringResource(R.string.kudos_heart_error_toast))
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val actions = remember(viewModel, clipboard, scope) {
        KudoDetailActions(
            onBack = { currentBack() },
            onRefresh = viewModel::onKudoDetailPullToRefresh,
            onHeartTap = viewModel::onHeartTap,
            onCopyLink = { kudosId -> copyShareLink(kudosId, clipboard, scope) { currentShowToast(linkCopied) } },
            onComingSoon = { currentComingSoon() },
        )
    }

    // One-shot, like the tab and All Kudos: a heart error raised while the app is in the background waits for the next
    // start. The tab and All Kudos are not composed meanwhile, so the detail is the one that shows it (a page failure
    // belongs to All Kudos, which was left when this opened).
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    KudosEvent.HeartFailed -> currentShowToast(heartFailed)
                    KudosEvent.AllKudosPageFailed -> Unit
                }
            }
        }
    }

    KudoDetailScreen(
        ui = screen,
        scrollState = scrollState,
        actions = actions,
        imageContent = { path, scale, imageModifier -> KudosStorageImage(path, scale, imageModifier) },
        modifier = modifier,
    )

    if (errorPopupAllowed && state.showKudoDetailErrorPopup) {
        LoadErrorDialog(onClose = viewModel::onKudoDetailErrorClose, onRetry = viewModel::onKudoDetailErrorRetry)
    }
}
