package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.kudos.components.BelowFieldPositionProvider

private val MenuGap = 4.dp
private val MenuMaxHeight = 252.dp
private val RowMinHeight = 48.dp
private val LoadingHeight = 72.dp

/**
 * The dropdown of a picker (recipients E06, hashtags E15, and the "@" list's error row): the look of the Kudos filter menu (deep container, 8 radius, outline,
 * 6 padding, at most 252 high and scrolling) directly under its anchor, [anchorHeight] high, 4 below it. The caller places the call
 * inside the anchor box. [focusable] false keeps the keyboard on the field that filters the list (the recipient picker); the hashtag
 * picker is focusable so Back closes it first. [row] draws one row with [WriteKudoPickerRow].
 */
@Composable
internal fun <T> WriteKudoPickerMenu(
    picker: WriteKudoPickerUi<T>,
    anchorHeight: Dp,
    width: Dp,
    focusable: Boolean,
    emptyText: String?,
    onDismiss: () -> Unit,
    row: @Composable (T) -> Unit,
) {
    val density = LocalDensity.current
    val positionProvider = remember(density, anchorHeight) {
        BelowFieldPositionProvider(
            fieldHeightPx = with(density) { anchorHeight.roundToPx() },
            gapPx = with(density) { MenuGap.roundToPx() },
        )
    }
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = focusable),
    ) {
        WriteKudoPickerMenuContent(picker, width, emptyText, row)
    }
}

/** The box of the dropdown without the popup window, so previews can draw it in place. */
@Composable
internal fun <T> WriteKudoPickerMenuContent(
    picker: WriteKudoPickerUi<T>,
    width: Dp,
    emptyText: String?,
    row: @Composable (T) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    Column(
        Modifier
            .width(width)
            .heightIn(max = MenuMaxHeight)
            .clip(shape)
            .background(colors.surfaceContainerLowest)
            .border(1.dp, colors.outline, shape)
            .verticalScroll(rememberScrollState())
            .padding(6.dp),
    ) {
        when (picker) {
            WriteKudoPickerUi.Loading -> {
                val description = stringResource(R.string.a11y_home_loading)
                Box(Modifier.fillMaxWidth().heightIn(min = LoadingHeight), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp).semantics { contentDescription = description },
                        color = colors.primary,
                        strokeWidth = 2.dp,
                    )
                }
            }
            WriteKudoPickerUi.Error -> {
                // The "@" list failed: one row, announced when it appears and not clickable (the same text as the failed-load toast).
                Text(
                    text = stringResource(R.string.home_load_error_message),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = RowMinHeight)
                        .testTag("writeKudoMentionError")
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .padding(horizontal = 4.dp, vertical = 14.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant,
                )
            }
            is WriteKudoPickerUi.Ready ->
                if (picker.rows.isEmpty() && emptyText != null) {
                    Text(
                        text = emptyText,
                        modifier = Modifier.fillMaxWidth().heightIn(min = RowMinHeight).padding(horizontal = 4.dp, vertical = 14.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                    )
                } else {
                    picker.rows.forEach { row(it) }
                }
        }
    }
}

/** One 48 high tappable row of a picker menu. */
@Composable
internal fun WriteKudoPickerRow(tag: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .testTag(tag)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = RowMinHeight)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) { content() }
}
