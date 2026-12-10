package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.PopupPositionProvider

/**
 * Puts the filter menu directly below the field, left edges aligned (design: button 6891:19734 at y400-440, menu 6891:20453 at
 * y444, 4 below), and never flips above it like Material's DropdownMenu does when the menu does not fit under the anchor.
 *
 * The anchor is the 48 touch target; the visual field is [fieldHeightPx] high and centred in it, so the top of the menu is
 * [fieldHeightPx] / 2 + [gapPx] below the anchor's centre. Only when the window is too short for the menu is it pulled up
 * (overlapping the field) so that it stays on screen.
 */
internal class BelowFieldPositionProvider(
    private val fieldHeightPx: Int,
    private val gapPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = if (layoutDirection == LayoutDirection.Ltr) anchorBounds.left else anchorBounds.right - popupContentSize.width
        val below = anchorBounds.center.y + fieldHeightPx / 2 + gapPx
        return IntOffset(
            x = x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
            y = below.coerceAtMost(windowSize.height - popupContentSize.height).coerceAtLeast(0),
        )
    }
}
