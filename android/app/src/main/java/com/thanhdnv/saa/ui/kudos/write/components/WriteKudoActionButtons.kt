package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

private val ButtonShape = RoundedCornerShape(4.dp)
private const val DISABLED_ALPHA = 0.4f

/** Tap target of both buttons: 48 high around the 40 high design button, centred in it. */
internal val WriteKudoActionRowHeight = 48.dp

/**
 * "actions" (6885:10002): "Huỷ" (flex 1, 40 high, 10 % accent fill, 1 border, white 14 Medium label + 24 x) and 16 right of it "Gửi đi"
 * (160 x 40, accent fill, 4 radius, dark label + 24 send icon). Gửi đi is dimmed and not clickable while Disabled and shows a
 * spinner in place of the icon while Sending; Huỷ is dimmed and inert while [WriteKudoScreenUi.locked].
 */
@Composable
internal fun WriteKudoActionButtons(ui: WriteKudoScreenUi, actions: WriteKudoActions, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        CancelButton(enabled = !ui.locked, onClick = actions.onCancel, modifier = Modifier.weight(1f))
        SendButton(ui.sendButton, actions.onSend)
    }
}

@Composable
private fun CancelButton(enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .height(WriteKudoActionRowHeight)
            .testTag("writeKudoCancel")
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .background(colors.secondaryContainer, ButtonShape)
                .border(1.dp, colors.outline, ButtonShape),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.write_kudo_cancel), style = writeKudoText(14, 20, FontWeight.Medium), color = colors.onSecondaryContainer)
            Image(painterResource(R.drawable.kudos_ic_close), contentDescription = null, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun SendButton(state: WriteKudoSendButtonUi, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dimmed = state == WriteKudoSendButtonUi.Disabled
    val loading = stringResource(R.string.a11y_home_loading)
    Box(
        Modifier
            .width(160.dp)
            .height(WriteKudoActionRowHeight)
            .testTag("writeKudoSend")
            .clickable(enabled = state == WriteKudoSendButtonUi.Enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .alpha(if (dimmed) DISABLED_ALPHA else 1f)
                .background(colors.primary, ButtonShape),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.write_kudo_send), style = writeKudoText(14, 20, FontWeight.Medium), color = colors.onPrimary)
            if (state == WriteKudoSendButtonUi.Sending) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp).testTag("writeKudoSending").semantics { contentDescription = loading },
                    color = colors.onPrimary,
                    strokeWidth = 2.dp,
                )
            } else {
                Image(
                    painter = painterResource(R.drawable.write_kudo_ic_send),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    colorFilter = ColorFilter.tint(colors.onPrimary),
                )
            }
        }
    }
}
