package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.ui.home.components.HomeLoadingIndicator
import com.thanhdnv.saa.ui.home.components.HomeReloadHint

/**
 * Draws one block by its state inside its own area: spinner (reserving [loadingHeight] so the page does not jump), nothing or the
 * reload hint for a failed block, or [content]. The header of the block stays outside, so it shows in every state.
 */
@Composable
internal fun <T> KudosBlock(
    state: KudosBlockUi<T>,
    loadingHeight: Dp,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    when (state) {
        KudosBlockUi.Loading -> HomeLoadingIndicator(loadingHeight, modifier)
        is KudosBlockUi.Blank -> if (state.showReloadHint) HomeReloadHint(modifier.padding(horizontal = 20.dp))
        is KudosBlockUi.Content -> content(state.value)
    }
}
