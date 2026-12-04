package com.thanhdnv.saa.ui.awards.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/** Touch target of the field and of the menu rows (the design box is 40 high, centred inside it). */
internal val SelectorTouchHeight = 48.dp

/**
 * Award dropdown ("filter", node 6885:10759): 40 high field, 4 radius, 1 light-gold border, 10% gold fill, 8 padding,
 * 14/20 Regular name and the 24 arrow 4 apart; as wide as its content up to 248. The design has no open list, so the menu
 * mirrors the language selector (dark surface, light-gold border, selected row highlighted). Open/closed is local state;
 * [initiallyExpanded] exists for previews. A row tap calls [onSelected] (also for the selected row) and closes the menu.
 */
@Composable
internal fun AwardsSelector(
    options: List<AwardOptionUi>,
    selectedId: String,
    selectedName: String,
    onSelected: (awardId: String) -> Unit,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val description = stringResource(R.string.awards_selector_a11y, selectedName)
    val shape = RoundedCornerShape(4.dp)

    Box(modifier) {
        Box(
            modifier = Modifier
                .heightIn(min = SelectorTouchHeight)
                .clickable(role = Role.DropdownList) { expanded = true }
                .semantics { contentDescription = description },
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 248.dp)
                    .heightIn(min = 40.dp)
                    .clip(shape)
                    .background(colors.secondaryContainer)
                    .border(1.dp, colors.outline, shape)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedName,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Image(painterResource(R.drawable.ic_dropdown_arrow), contentDescription = null, modifier = Modifier.size(24.dp))
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.surfaceContainer,
            border = BorderStroke(1.dp, colors.outline),
        ) {
            options.forEach { option ->
                val isSelected = option.id == selectedId
                DropdownMenuItem(
                    text = { Text(option.name, style = MaterialTheme.typography.bodyLarge, color = colors.onSurface) },
                    onClick = {
                        expanded = false
                        onSelected(option.id)
                    },
                    modifier = Modifier
                        .heightIn(min = SelectorTouchHeight)
                        .background(if (isSelected) colors.secondaryContainer else Color.Transparent)
                        .semantics { selected = isSelected },
                )
            }
        }
    }
}
