package com.thanhdnv.saa.ui.shell

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.thanhdnv.saa.R

/** Logout confirmation (SCR003 E03). Back, a tap outside and Cancel all mean "stay": they call [onDismiss]. */
@Composable
fun LogoutConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.logout_confirm_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.logout_confirm_cancel)) }
        },
        text = { Text(stringResource(R.string.logout_confirm_message)) },
    )
}
