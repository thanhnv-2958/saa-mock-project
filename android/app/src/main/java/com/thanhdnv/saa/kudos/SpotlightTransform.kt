package com.thanhdnv.saa.kudos

/**
 * Zoom and pan of the Spotlight board (F005 ALG-003), in pixels. Held in memory only. Every value this class hands
 * out is already clamped: scale in 1..4, offset within `w*(scale-1)/2` by `h*(scale-1)/2`; scale 1 means offset 0.
 * The default value is the reset state (double tap).
 */
data class SpotlightTransform(val scale: Float = MIN_SCALE, val offsetX: Float = 0f, val offsetY: Float = 0f) {
    /**
     * Applies a gesture frame: [zoomChange] multiplies the scale, [panX]/[panY] move the content, [widthPx] x
     * [heightPx] is the measured board. A non-finite or non-positive zoom change and a non-finite pan are ignored.
     */
    fun applied(zoomChange: Float, panX: Float, panY: Float, widthPx: Int, heightPx: Int): SpotlightTransform {
        val zoom = if (zoomChange.isFinite() && zoomChange > 0f) zoomChange else 1f
        val newScale = (scale * zoom).coerceIn(MIN_SCALE, MAX_SCALE)
        val maxX = widthPx.coerceAtLeast(0) * (newScale - 1f) / 2f
        val maxY = heightPx.coerceAtLeast(0) * (newScale - 1f) / 2f
        return SpotlightTransform(
            scale = newScale,
            offsetX = clampOffset(offsetX + finiteOrZero(panX), maxX),
            offsetY = clampOffset(offsetY + finiteOrZero(panY), maxY),
        )
    }

    private fun finiteOrZero(value: Float): Float = if (value.isFinite()) value else 0f

    // max <= 0 gives a plain 0f (never -0f, which a data-class equals would tell apart from 0f).
    private fun clampOffset(value: Float, max: Float): Float = if (max <= 0f) 0f else value.coerceIn(-max, max)

    companion object {
        const val MIN_SCALE = 1f
        const val MAX_SCALE = 4f
    }
}
