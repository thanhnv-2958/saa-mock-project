package com.thanhdnv.saa.ui.shell

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import com.thanhdnv.saa.R

/**
 * Session expired or revoked (SCR003 E04, shown over Home or Profile). Only [onOk] closes it: Back and taps outside
 * are consumed by the dialog window and do nothing, so the user cannot stay signed in with a rejected session.
 */
@Composable
fun SessionExpiredDialog(onOk: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        confirmButton = {
            TextButton(onClick = onOk) { Text(stringResource(R.string.session_expired_ok)) }
        },
        text = { Text(stringResource(R.string.session_expired_message)) },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    )
}
