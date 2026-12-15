package com.thanhdnv.saa.ui.kudos.write.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

private val ToolbarHeight = 24.dp

private class FormatTool(val tag: String, @DrawableRes val icon: Int, @StringRes val label: Int)

private val FormatTools = listOf(
    FormatTool("bold", R.drawable.write_kudo_ic_bold, R.string.a11y_write_kudo_format_bold),
    FormatTool("italic", R.drawable.write_kudo_ic_italic, R.string.a11y_write_kudo_format_italic),
    FormatTool("strike", R.drawable.write_kudo_ic_strike, R.string.a11y_write_kudo_format_strike),
    FormatTool("numbered", R.drawable.write_kudo_ic_numbered, R.string.a11y_write_kudo_format_numbered),
    FormatTool("link", R.drawable.write_kudo_ic_link, R.string.a11y_write_kudo_format_link),
    FormatTool("quote", R.drawable.write_kudo_ic_quote, R.string.a11y_write_kudo_format_quote),
)

/**
 * "mms_C_Chức năng" (6885:9918): six 24x24 tiles (4 padding, 16 icon; bold, italic, strike, numbered list, link, quote) each closed
 * by a 0.447 right border, then the "Tiêu chuẩn cộng đồng" text button filling the rest (10 / 16, underlined, #E46060). The tiles
 * only fire [onFormatTap] (FR-315: toast "Sắp ra mắt"); every control is inert while [locked]. The bottom border belongs to the text box.
 */
@Composable
internal fun WriteKudoToolbar(
    locked: Boolean,
    onFormatTap: () -> Unit,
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
            val label = stringResource(tool.label)
            Box(
                Modifier
                    .size(ToolbarHeight)
                    .then(rightBorder)
                    .testTag("writeKudoFormat:${tool.tag}")
                    .semantics { contentDescription = label }
                    .clickable(enabled = !locked, role = Role.Button, onClick = onFormatTap),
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
