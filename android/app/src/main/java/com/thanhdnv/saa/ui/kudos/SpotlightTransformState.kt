package com.thanhdnv.saa.ui.kudos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.thanhdnv.saa.kudos.SpotlightTransform
import com.thanhdnv.saa.ui.kudos.components.SpotlightTransformUi

/**
 * Zoom and pan of the Spotlight board while the Kudos tab shows (F005 A10, ALG-003). Each gesture frame goes through
 * [SpotlightTransform.applied], so what [ui] hands the board is always clamped (scale 1..4, offset within the zoomed
 * board); a double tap goes back to 1x. Held in composition only: leaving the tab or the session starts at 1x again
 * (the clarifications keep filters, page and scroll, not the zoom).
 */
@Stable
internal class SpotlightTransformState {
    private var transform by mutableStateOf(SpotlightTransform())

    val ui: SpotlightTransformUi
        get() = transform.let { SpotlightTransformUi(it.scale, it.offsetX, it.offsetY) }

    /** One gesture frame on a board of [widthPx] x [heightPx]. */
    fun onTransform(zoomChange: Float, panX: Float, panY: Float, widthPx: Int, heightPx: Int) {
        transform = transform.applied(zoomChange, panX, panY, widthPx, heightPx)
    }

    fun onDoubleTap() {
        transform = SpotlightTransform()
    }
}

@Composable
internal fun rememberSpotlightTransformState(): SpotlightTransformState = remember { SpotlightTransformState() }
