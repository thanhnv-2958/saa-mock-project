package com.thanhdnv.saa.ui.kudos.standards

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.thanhdnv.saa.ui.kudos.standards.components.CommunityStandardsScreen

/**
 * Community Standards (F007 A13; [iOS] Sun*Kudos_Tiêu chuẩn cộng đồng xms7csmDhD), over the Write Kudo form while the shell
 * shows it, without the shell header. Static text: no state, no network (FR-352). The scroll position is saved, so it
 * survives a rotation; a new open composes a new route, at the top.
 *
 * @param onBack the top-bar back: the shell returns to the form, every field kept.
 */
@Composable
fun CommunityStandardsRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    CommunityStandardsScreen(scrollState = scrollState, onBack = onBack, modifier = modifier)
}
