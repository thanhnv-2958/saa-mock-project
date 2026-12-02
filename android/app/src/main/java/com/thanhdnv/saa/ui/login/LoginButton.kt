package com.thanhdnv.saa.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/**
 * "LOGIN With Google" button (node 6885:8969, 246x40). While [isLoading] a spinner shows on the LEFT, label and
 * Google icon stay, and taps are ignored so a double tap can never start two sign-ins.
 */
@Composable
internal fun LoginButton(
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loadingDescription = stringResource(R.string.a11y_login_in_progress)
    Button(
        onClick = { if (!isLoading) onClick() },
        modifier = modifier.size(width = 246.dp, height = 40.dp),
        shape = RoundedCornerShape(4.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp).semantics { contentDescription = loadingDescription },
                    color = LocalContentColor.current,
                    strokeWidth = 2.dp,
                )
            }
            Text(text = stringResource(R.string.login_button_label), style = MaterialTheme.typography.labelLarge)
            Image(painterResource(R.drawable.ic_google), contentDescription = null, modifier = Modifier.size(24.dp))
        }
    }
}
