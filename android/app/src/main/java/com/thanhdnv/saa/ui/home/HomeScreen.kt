package com.thanhdnv.saa.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/** Shown when the session carries no email (SCR002 E01 empty behaviour: dash). */
private const val NO_EMAIL = "—"

/**
 * Temporary Home (SCR002): the signed-in email (E01) and Logout (E02). There is no MoMorph design for it, so it uses
 * theme tokens only and a minimal layout; it is drawn edge-to-edge with content kept clear of the system bars.
 */
@Composable
fun HomeScreen(
    email: String,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier,
    logoutEnabled: Boolean = true,
) {
    val shownEmail = email.ifBlank { NO_EMAIL }
    val emailDescription = stringResource(R.string.a11y_home_signed_in_email, shownEmail)
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = shownEmail,
                modifier = Modifier.semantics { contentDescription = emailDescription },
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Button(onClick = onLogoutClick, enabled = logoutEnabled) {
                Text(text = stringResource(R.string.home_logout), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
