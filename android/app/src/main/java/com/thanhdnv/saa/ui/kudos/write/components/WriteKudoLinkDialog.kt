package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/**
 * The link dialog (DEC-022), opened by the Link tile: a title, one URL field, an error line, "Huỷ" / "Chèn". The design has no
 * dialog, so it is the dialog the app already uses (Material AlertDialog on the theme tokens: logout and load-error dialogs, gold
 * text buttons) with the form's white field box inside. The URL field is empty at first: "Chèn" is disabled and no error shows; the
 * error line appears only once an invalid address has been typed ([WriteKudoLinkDialogUi.showError]). Back, a tap outside and "Huỷ"
 * call [onDismiss]; "Chèn" and the keyboard's Done call [onConfirm] only while [WriteKudoLinkDialogUi.canInsert].
 */
@Composable
internal fun WriteKudoLinkDialog(
    ui: WriteKudoLinkDialogUi,
    onUrlChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("writeKudoLinkDialog"),
        title = { Text(stringResource(R.string.write_kudo_link_dialog_title)) },
        text = { WriteKudoLinkDialogBody(ui, onUrlChange, onConfirm) },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = ui.canInsert, modifier = Modifier.testTag("writeKudoLinkInsert")) {
                Text(stringResource(R.string.write_kudo_link_insert))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("writeKudoLinkCancel")) {
                Text(stringResource(R.string.write_kudo_cancel))
            }
        },
    )
}

/** URL field in the form's white box (40 high, 10.723 padding, red border while the address is invalid) and the one-line error. */
@Composable
internal fun WriteKudoLinkDialogBody(ui: WriteKudoLinkDialogUi, onUrlChange: (String) -> Unit, onConfirm: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val hint = stringResource(R.string.write_kudo_link_url_hint)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos {} // the dialog's window lays the field out first: a request before that throws "not initialized"
        runCatching { focus.requestFocus() } // still not attached: the field just opens unfocused, a tap focuses it
    }
    Column(Modifier.fillMaxWidth()) {
        BasicTextField(
            value = ui.url,
            onValueChange = onUrlChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = WriteKudoFieldHeight)
                .writeKudoFieldBox(ui.showError)
                .padding(horizontal = 10.723.dp)
                .focusRequester(focus)
                .testTag("writeKudoLinkUrl")
                .semantics { contentDescription = hint },
            singleLine = true,
            textStyle = writeKudoText().copy(color = colors.onPrimary),
            cursorBrush = SolidColor(colors.onPrimary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (ui.canInsert) onConfirm() }),
            decorationBox = { inner ->
                Box(Modifier.heightIn(min = WriteKudoFieldHeight), contentAlignment = Alignment.CenterStart) {
                    if (ui.url.isEmpty()) Text(hint, style = writeKudoText(), color = colors.onSurfaceVariant)
                    inner()
                }
            },
        )
        if (ui.showError) {
            // colorScheme.error, not the form's red: the dialog is the dark surface the theme's error token was picked for.
            Text(
                text = stringResource(R.string.write_kudo_error_link_url),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("writeKudoLinkError"),
                style = writeKudoText(),
                color = colors.error,
            )
        }
    }
}
