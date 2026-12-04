package com.thanhdnv.saa.ui.awards

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thanhdnv.saa.awards.AwardsScrollTarget
import com.thanhdnv.saa.awards.AwardsViewModel
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.awards.components.AwardsBackground
import com.thanhdnv.saa.ui.awards.components.AwardsBody
import com.thanhdnv.saa.ui.home.AwardImageResolver
import com.thanhdnv.saa.ui.home.components.LoadErrorDialog
import com.thanhdnv.saa.ui.home.components.PinnedHeaderScreen
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/**
 * Awards tab of the signed-in shell (F004 A5-A12, [iOS] Award_MVP b2BuS8HYIt): asks [AwardsViewModel] to load on its
 * first open of the session, maps its state to [AwardsBody] in [language] under the pinned [header], carries out the
 * selection's one-shot scroll and shows this tab's load-error popup. Pull-to-refresh, Retry, Close and the award menu go
 * straight to the ViewModel; the shell owns the header, the scroll state and the Kudos "Chi tiết" tap.
 *
 * @param scrollState hoisted by the shell, so the position survives a visit to another tab.
 * @param errorPopupAllowed false while a dialog that outranks the popup is up (session expired, logout confirm).
 */
@Composable
fun AwardsRoute(
    viewModel: AwardsViewModel,
    language: AppLanguage,
    scrollState: ScrollState,
    errorPopupAllowed: Boolean,
    header: @Composable () -> Unit,
    onKudosDetailClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val screen = remember(state, language) { AwardsUiMapper.toUi(state, language, AwardImageResolver::resolve) }
    val imageTop = remember { mutableStateOf<Int?>(null) } // written on layout, read by the scroll only: no recomposition

    LaunchedEffect(viewModel) { viewModel.onOpened() }
    // A pick's scroll cut short by leaving the tab must not run on return: the hoisted position stays. A Top request
    // set before this route composes (Home's entry points) is not affected: it is only dropped on the way out.
    DisposableEffect(viewModel) { onDispose { viewModel.onScrollHandled() } }
    PendingScrollEffect(state.selection.pendingScroll, scrollState, imageTop, viewModel::onScrollHandled)

    PinnedHeaderScreen(
        scrollState = scrollState,
        isRefreshing = screen.isRefreshing,
        onRefresh = viewModel::onPullToRefresh,
        header = header,
        background = { AwardsBackground() },
        modifier = modifier,
    ) {
        Spacer(Modifier.height(40.dp)) // design: 40 between the header and the KUDOS banner
        AwardsBody(
            detail = screen.detail,
            onAwardSelected = viewModel::onAwardSelected,
            onKudosDetailClick = onKudosDetailClick,
            onImageBlockPositioned = { imageTop.value = it },
        )
    }

    if (errorPopupAllowed && state.showErrorPopup) {
        LoadErrorDialog(onClose = viewModel::onErrorClose, onRetry = viewModel::onErrorRetry)
    }
}

/**
 * Carries out [target], then reports it handled. Top -> the page top. ImageBlock -> the award picture's y inside the
 * body: the page starts below the pinned header, so the picture lands the design's 40 under the header, never behind it.
 * A drag that interrupts the scroll ends the request (the user took over); a newer request cancels this effect
 * instead and leaves the request to the next run, and leaving the tab drops the request ([AwardsRoute]).
 */
@Composable
private fun PendingScrollEffect(
    target: AwardsScrollTarget?,
    scrollState: ScrollState,
    imageTop: MutableState<Int?>,
    onHandled: () -> Unit,
) {
    LaunchedEffect(target) {
        if (target == null) return@LaunchedEffect
        try {
            when (target) {
                AwardsScrollTarget.Top -> scrollState.scrollTo(0)
                AwardsScrollTarget.ImageBlock ->
                    scrollState.animateScrollTo(snapshotFlow { imageTop.value }.filterNotNull().first())
            }
        } catch (e: CancellationException) {
            ensureActive() // this effect was cancelled: rethrows, the request stays pending
        }
        onHandled()
    }
}
