package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale

/** One image of a Kudos; the list order is the position order (1..5). The path is a Storage path, never a URL. */
data class KudoImageUi(val storagePath: String)

/** The detail card: the same card as the list plus its 0..5 images. */
data class KudoDetailCardUi(val card: KudosCardUi, val images: List<KudoImageUi>)

/**
 * Loading = spinner (E16); Blank(showReloadHint) = failed, the hint shows after the error popup was closed (E18);
 * Content(null) = not found (E17); Content(card) = the card.
 */
data class KudoDetailScreenUi(val content: KudosBlockUi<KudoDetailCardUi?>, val isRefreshing: Boolean)

/** Sender, receiver and hashtag all go to [onComingSoon] (FR-287): a hashtag never reaches a filter. No "Xem chi tiết" (D032). */
data class KudoDetailActions(
    val onBack: () -> Unit,                    // top-bar back (E01)
    val onRefresh: () -> Unit,                 // pull, in every state (D040)
    val onHeartTap: (kudosId: String) -> Unit, // only fired when heart.enabled && !heart.pending
    val onCopyLink: (kudosId: String) -> Unit,
    val onComingSoon: () -> Unit,
)

/**
 * Draws one Storage image into [modifier] (already sized and clipped by the caller). Draws nothing while loading or on error,
 * so the caller's grey tile shows through (BR-017).
 */
typealias KudoImageContent = @Composable (storagePath: String, contentScale: ContentScale, modifier: Modifier) -> Unit
