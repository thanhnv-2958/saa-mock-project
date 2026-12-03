package com.thanhdnv.saa.ui.home.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.thanhdnv.saa.R

/**
 * Event / awards load error (clarifications 2026-12-02: popup with "Đóng" and "Thử lại"). No design exists, so it uses
 * the theme tokens like the logout dialog. Back and a tap outside mean "Close".
 */
@Composable
fun LoadErrorDialog(onClose: () -> Unit, onRetry: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = {
            TextButton(onClick = onRetry) { Text(stringResource(R.string.home_load_error_retry)) }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.home_load_error_close)) }
        },
        text = { Text(stringResource(R.string.home_load_error_message)) },
    )
}
