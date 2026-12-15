package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/**
 * "recipient" row (E05 + E06, 6885:9905): label "Người nhận *" and the 210 x 40 search field showing the chosen name and the dropdown
 * triangle. Closed, the field is a button that opens the picker; open, it is a text input (focused at once, FR-318) filtering the
 * rows of the dropdown that hangs 4 under it. The error (E20) sits under the field.
 */
@Composable
internal fun WriteKudoRecipientRow(ui: WriteKudoScreenUi, actions: WriteKudoActions) {
    val label = stringResource(R.string.write_kudo_recipient_label)
    val placeholder = stringResource(R.string.write_kudo_recipient_placeholder)
    val picker = ui.recipientPicker
    WriteKudoLabeledRow(label, required = true, field = WriteKudoFieldUi.Recipient, errors = ui.errors) {
        Box(Modifier.fillMaxWidth().height(WriteKudoFieldHeight)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(WriteKudoFieldHeight)
                    .writeKudoFieldBox(WriteKudoFieldUi.Recipient in ui.errors)
                    .then(
                        if (picker == null) {
                            Modifier.testTag("writeKudoRecipientField").clickable(enabled = !ui.locked, role = Role.Button, onClick = actions.onRecipientFieldTap)
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 10.723.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (picker == null) {
                        ClosedRecipientText(ui.recipientText, placeholder)
                    } else {
                        val focus = remember { FocusRequester() }
                        LaunchedEffect(Unit) { focus.requestFocus() }
                        WriteKudoTextInput(
                            value = ui.recipientText,
                            onValueChange = actions.onRecipientTextChange,
                            placeholder = placeholder,
                            description = label,
                            locked = ui.locked,
                            singleLine = true,
                            onBlur = {},
                            tag = "writeKudoRecipientField",
                            modifier = Modifier.focusRequester(focus),
                        )
                    }
                }
                Image(
                    painter = painterResource(R.drawable.ic_dropdown_arrow),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimary),
                )
            }
            if (picker != null) {
                WriteKudoPickerMenu(
                    picker = picker,
                    anchorHeight = WriteKudoFieldHeight,
                    width = WriteKudoFieldWidth,
                    focusable = false,
                    emptyText = stringResource(R.string.write_kudo_recipient_empty),
                    onDismiss = actions.onRecipientPickerDismiss,
                ) { recipient -> WriteKudoRecipientOption(recipient) { actions.onRecipientPicked(recipient.id) } }
            }
        }
    }
}

@Composable
private fun ClosedRecipientText(text: String, placeholder: String) {
    val colors = MaterialTheme.colorScheme
    if (text.isEmpty()) {
        Text(placeholder, style = writeKudoText(), color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    } else {
        Text(text, style = writeKudoText(), color = colors.onPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** One row of the recipient dropdown: the full name and, right-aligned, the department code. */
@Composable
internal fun WriteKudoRecipientOption(recipient: WriteKudoRecipientUi, onPicked: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    WriteKudoPickerRow("writeKudoRecipientOption:${recipient.id}", onPicked) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = recipient.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(recipient.departmentCode, style = writeKudoText(), color = colors.onSurfaceVariant, maxLines = 1)
        }
    }
}
