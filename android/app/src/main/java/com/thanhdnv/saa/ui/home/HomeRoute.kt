package com.thanhdnv.saa.ui.home

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thanhdnv.saa.home.HomeViewModel
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.home.components.AwardCardUi
import com.thanhdnv.saa.ui.home.components.HomeContent
import com.thanhdnv.saa.ui.home.components.HomeTapTarget
import com.thanhdnv.saa.ui.home.components.LoadErrorDialog

/**
 * Home tab of the signed-in shell (SCR002): maps [HomeViewModel]'s data to [HomeContent] in [language] and shows the
 * load-error popup. Pull-to-refresh, Retry and Close go straight to the ViewModel; the shell owns the header, the
 * scroll state (so the position survives a visit to Profile) and what every other tap does.
 *
 * @param errorPopupAllowed false while a dialog that outranks the popup is up (session expired, logout confirm).
 */
@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    language: AppLanguage,
    scrollState: ScrollState,
    errorPopupAllowed: Boolean,
    onTap: (HomeTapTarget) -> Unit,
    onAwardDetailClick: (AwardCardUi) -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val now by viewModel.now.collectAsStateWithLifecycle()
    val content = remember(state, now, language) {
        HomeUiMapper.toUi(state, now, language, AwardImageResolver::resolve)
    }

    HomeContent(
        state = content,
        scrollState = scrollState,
        onRefresh = viewModel::onPullToRefresh,
        onTap = onTap,
        onAwardDetailClick = onAwardDetailClick,
        header = header,
        modifier = modifier,
    )

    if (errorPopupAllowed && state.showErrorPopup) {
        LoadErrorDialog(onClose = viewModel::onErrorClose, onRetry = viewModel::onErrorRetry)
    }
}
