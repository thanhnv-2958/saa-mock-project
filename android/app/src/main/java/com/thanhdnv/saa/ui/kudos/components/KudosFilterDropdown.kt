package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thanhdnv.saa.R

private val FieldWidth = 129.dp
private val FieldMaxFontSize = 14.sp
private val FieldMinFontSize = 10.sp

/**
 * Filter button ("dropdown", nodes 6885:9088 / 6885:9089, 129x40) and its menu ("mms_A_Dropdown-Hashtag", node 6891:20453 of
 * [iOS] Sun*Kudos_dropdown hashtag, 129 wide: #00070C panel, 1 light-gold border, 8 radius, 6 padding, rows 40 with 4 radius;
 * the selected row has the 10% gold fill and Bold text with a gold glow). The field is 40 high inside a 48 touch target.
 *
 * The button shows the selected label, else [placeholder]. Open/closed is local state ([initiallyExpanded] is for previews); a row
 * tap calls [onSelected] (also for the selected row: the caller clears it) and closes the menu; a tap outside or Back closes it
 * without a change (the popup consumes Back). No rows (options still loading or failed) means the menu does not open.
 *
 * The menu opens 4 below the visual field, left aligned and as wide as the field (129, node 6891:20453), at most 252 high (6 rows
 * plus the 6 padding); more rows scroll inside it. It is a [Popup] with [BelowFieldPositionProvider] rather than a Material
 * DropdownMenu, which flips above the field when the menu does not fit below. Rows are 117 wide, 40 high at least, so a long
 * hashtag wraps to as many lines as it needs, never ellipsized (the row grows). The field text is one line, 14 at most,
 * and steps down to 10 only when the label does not fit the 87 between the padding and the arrow (EN "Department").
 */
@Composable
internal fun KudosFilterDropdown(
    placeholder: String,
    options: List<KudosFilterOptionUi>,
    selectedValue: String?,
    onSelected: (value: String) -> Unit,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val selectedLabel = options.firstOrNull { it.value == selectedValue }?.label
    val shown = selectedLabel ?: placeholder
    val description = stringResource(R.string.a11y_kudos_filter, placeholder, shown)
    val shape = RoundedCornerShape(4.dp)

    Box(modifier) {
        Box(
            Modifier
                .width(FieldWidth)
                .heightIn(min = 48.dp)
                .clickable(role = Role.DropdownList) { expanded = true }
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Row(
                Modifier
                    .width(FieldWidth)
                    .heightIn(min = 40.dp)
                    .clip(shape)
                    .background(colors.secondaryContainer)
                    .border(1.dp, colors.outline, shape)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = shown,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(minFontSize = FieldMinFontSize, maxFontSize = FieldMaxFontSize),
                )
                Image(painterResource(R.drawable.ic_dropdown_arrow), contentDescription = null, modifier = Modifier.size(24.dp))
            }
            if (expanded && options.isNotEmpty()) {
                FilterMenu(
                    options = options,
                    selectedValue = selectedValue,
                    onDismiss = { expanded = false },
                    onSelected = { value -> expanded = false; onSelected(value) },
                )
            }
        }
    }
}
