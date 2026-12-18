package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

private val PopupGap = 4.dp // the gap the pickers keep under their field

/**
 * The "@" suggestion list (DEC-023, FR-324): the dropdown box of the recipient picker (deep container, 8 radius, outline, 252 high at
 * most and scrolling) with the same rows, name and, right-aligned, department code (D031). Loading is the spinner, a failed list one error row. It hangs under
 * the text box ([width] wide, left edges aligned), 4 below it, or above the box when the keyboard leaves no room below: the caret
 * position is not used (the editor does not always know it). Not focusable, so the keyboard and the caret stay in the editor, and a
 * tap outside passes through; the ViewModel closes it. A list with no match draws nothing (the "@" list hides when nothing matches).
 * Call it inside the box it hangs from.
 */
@Composable
internal fun WriteKudoMentionPopup(
    picker: WriteKudoPickerUi<WriteKudoRecipientUi>,
    width: Dp,
    onPicked: (id: String) -> Unit,
) {
    if (picker is WriteKudoPickerUi.Ready && picker.rows.isEmpty()) return
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    val positionProvider = remember(density, imeBottom) {
        BelowOrAboveBoxPositionProvider(gapPx = with(density) { PopupGap.roundToPx() }, bottomInsetPx = imeBottom)
    }
    Popup(popupPositionProvider = positionProvider, properties = PopupProperties(focusable = false)) {
        WriteKudoMentionMenu(picker, width, onPicked, Modifier.testTag("writeKudoMentionPopup"))
    }
}

/** The box of the popup without the popup window, so previews can draw it in place. */
@Composable
internal fun WriteKudoMentionMenu(
    picker: WriteKudoPickerUi<WriteKudoRecipientUi>,
    width: Dp,
    onPicked: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        WriteKudoPickerMenuContent(picker, width, emptyText = null) { person ->
            WriteKudoMentionRow(person) { onPicked(person.id) }
        }
    }
}

/** One row, drawn like [WriteKudoRecipientOption] but with the tag `writeKudoMentionRow:<id>`. */
@Composable
private fun WriteKudoMentionRow(person: WriteKudoRecipientUi, onPicked: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    WriteKudoPickerRow("writeKudoMentionRow:${person.id}", onPicked) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = person.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(person.departmentCode, style = writeKudoText(), color = colors.onSurfaceVariant, maxLines = 1)
        }
    }
}

/**
 * Left edges aligned with the box; [gapPx] under it when the popup fits above the keyboard ([bottomInsetPx] of the window), else
 * [gapPx] over it. When neither fits it is kept on screen (pulled up).
 */
private class BelowOrAboveBoxPositionProvider(private val gapPx: Int, private val bottomInsetPx: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = if (layoutDirection == LayoutDirection.Ltr) anchorBounds.left else anchorBounds.right - popupContentSize.width
        val limit = windowSize.height - bottomInsetPx
        val below = anchorBounds.bottom + gapPx
        val above = anchorBounds.top - gapPx - popupContentSize.height
        val y = if (below + popupContentSize.height <= limit || above < 0) below else above
        return IntOffset(
            x = x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
            y = y.coerceAtMost(limit - popupContentSize.height).coerceAtLeast(0),
        )
    }
}
