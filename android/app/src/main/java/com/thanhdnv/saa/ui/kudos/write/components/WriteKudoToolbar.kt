package com.thanhdnv.saa.ui.kudos.write.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

private val ToolbarHeight = 24.dp

private class FormatTool(val format: WriteKudoFormatUi, val tag: String, @DrawableRes val icon: Int, @StringRes val label: Int)

private val FormatTools = listOf(
    FormatTool(WriteKudoFormatUi.Bold, "bold", R.drawable.write_kudo_ic_bold, R.string.a11y_write_kudo_format_bold),
    FormatTool(WriteKudoFormatUi.Italic, "italic", R.drawable.write_kudo_ic_italic, R.string.a11y_write_kudo_format_italic),
    FormatTool(WriteKudoFormatUi.Strike, "strike", R.drawable.write_kudo_ic_strike, R.string.a11y_write_kudo_format_strike),
    FormatTool(WriteKudoFormatUi.NumberedList, "numbered", R.drawable.write_kudo_ic_numbered, R.string.a11y_write_kudo_format_numbered),
    FormatTool(WriteKudoFormatUi.Link, "link", R.drawable.write_kudo_ic_link, R.string.a11y_write_kudo_format_link),
    FormatTool(WriteKudoFormatUi.Quote, "quote", R.drawable.write_kudo_ic_quote, R.string.a11y_write_kudo_format_quote),
)

/**
 * "mms_C_Chức năng" (6885:9918): six 24x24 tiles (4 padding, 16 icon; bold, italic, strike, numbered list, link, quote) each closed
 * by a 0.447 right border, then the "Tiêu chuẩn cộng đồng" text button filling the rest (10 / 16, underlined, #E46060). A tile fires
 * [onFormatToggle] with its format. The five style tiles are toggles (checkbox role, FR-321); Link stays a button, as it opens the
 * URL dialog. A tile whose format is in [activeFormats] is filled with the border colour, the look of a ticked checkbox on this
 * screen (the design has no active state). Every control is inert while [locked]. The bottom border belongs to the text box.
 */
@Composable
internal fun WriteKudoToolbar(
    locked: Boolean,
    activeFormats: Set<WriteKudoFormatUi>,
    onFormatToggle: (WriteKudoFormatUi) -> Unit,
    onCommunityStandards: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val border = MaterialTheme.colorScheme.outline
    val stroke = with(LocalDensity.current) { WriteKudoHairline.toPx() }
    val rightBorder = Modifier.drawBehind {
        drawLine(border, Offset(size.width - stroke / 2, 0f), Offset(size.width - stroke / 2, size.height), stroke)
    }
    Row(modifier.fillMaxWidth().height(ToolbarHeight), verticalAlignment = Alignment.CenterVertically) {
        FormatTools.forEach { tool ->
            val active = tool.format in activeFormats
            val label = stringResource(tool.label)
            val state = stringResource(if (active) R.string.a11y_write_kudo_format_on else R.string.a11y_write_kudo_format_off)
            val isToggle = tool.format != WriteKudoFormatUi.Link
            val onClick = { onFormatToggle(tool.format) }
            Box(
                Modifier
                    .size(ToolbarHeight)
                    .then(if (active) Modifier.background(border) else Modifier)
                    .then(rightBorder)
                    .testTag("writeKudoFormat:${tool.tag}")
                    .semantics {
                        contentDescription = label
                        if (isToggle || active) stateDescription = state
                    }
                    .then(
                        if (isToggle) {
                            Modifier.toggleable(value = active, enabled = !locked, role = Role.Checkbox, onValueChange = { onClick() })
                        } else {
                            Modifier.clickable(enabled = !locked, role = Role.Button, onClick = onClick)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(tool.icon), contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("writeKudoCommunityStandards")
                .clickable(enabled = !locked, role = Role.Button, onClick = onCommunityStandards)
                .padding(horizontal = 7.149.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.write_kudo_community_standards),
                style = writeKudoText(10, 16),
                color = WriteKudoLinkRed,
                textDecoration = TextDecoration.Underline,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}
