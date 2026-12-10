package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.thanhdnv.saa.R

private val FieldWidth = 129.dp
private val FieldHeight = 40.dp
private val MenuGap = 4.dp
private val MenuMaxHeight = 252.dp
private val RowMinHeight = 40.dp

/**
 * The popup of [KudosFilterDropdown]: 129 wide, at most 252 high, scrolling when there are more rows than fit. It opens at the top,
 * except that a selected row below the visible part is scrolled into view once (no animation of the opening; the scroll is
 * instant), so the current choice is never hidden after reopening. A selection already visible leaves the scroll at the top.
 */
@Composable
internal fun FilterMenu(
    options: List<KudosFilterOptionUi>,
    selectedValue: String?,
    onDismiss: () -> Unit,
    onSelected: (value: String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val positionProvider = remember(density) {
        BelowFieldPositionProvider(
            fieldHeightPx = with(density) { FieldHeight.roundToPx() },
            gapPx = with(density) { MenuGap.roundToPx() },
        )
    }
    val selectedRowRequester = remember { BringIntoViewRequester() }
    val hasSelection = options.any { it.value == selectedValue }
    val shape = RoundedCornerShape(8.dp)
    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        // Runs in the popup's own composition (its window lays out separately from the field's): wait one frame so the rows are
        // measured and attached before asking the scroll container to reveal the selected one.
        LaunchedEffect(Unit) {
            if (hasSelection) {
                withFrameNanos { }
                selectedRowRequester.bringIntoView()
            }
        }
        Column(
            Modifier
                .width(FieldWidth)
                .heightIn(max = MenuMaxHeight)
                .clip(shape)
                .background(colors.surfaceContainerLowest)
                .border(1.dp, colors.outline, shape)
                .verticalScroll(rememberScrollState())
                .padding(6.dp),
        ) {
            options.forEach { option ->
                val isSelected = option.value == selectedValue
                FilterRow(
                    label = option.label,
                    isSelected = isSelected,
                    modifier = if (isSelected) Modifier.bringIntoViewRequester(selectedRowRequester) else Modifier,
                ) { onSelected(option.value) }
            }
        }
    }
}

@Composable
internal fun FilterRow(label: String, isSelected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val selectedText = stringResource(R.string.a11y_kudos_filter_selected)
    val glow = Shadow(color = colors.secondary, blurRadius = 6f)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(if (isSelected) colors.secondaryContainer else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                selected = isSelected
                if (isSelected) stateDescription = selectedText
            }
            .heightIn(min = RowMinHeight)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = 0.1.sp,
                shadow = if (isSelected) glow else null,
            ),
            color = colors.onSurface,
        )
    }
}
