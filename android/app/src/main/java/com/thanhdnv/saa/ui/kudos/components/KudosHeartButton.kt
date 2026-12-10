package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thanhdnv.saa.R

/**
 * "Hearts" (node I6885:9092;89:2973, 44x16, 1.85 apart): count 10/14.8 Regular, then the 16 heart (red #D4271D). Not hearted =
 * the outlined heart, hearted = filled, [KudosHeartUi.pending] = a small spinner in place of the heart (the tap is ignored),
 * not [KudosHeartUi.enabled] (sent by me) = grey filled heart, tap does nothing. 48 touch target; [onClick] is only fired
 * when the button is enabled and not pending. The description reads "n tim" plus the state.
 */
@Composable
internal fun KudosHeartButton(heart: KudosHeartUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val clickable = heart.enabled && !heart.pending
    val count = pluralStringResource(R.plurals.kudos_heart_count, heart.count, heart.count)
    val state = stringResource(
        when {
            !heart.enabled -> R.string.a11y_kudos_heart_disabled
            heart.hearted -> R.string.a11y_kudos_heart_on
            else -> R.string.a11y_kudos_heart_off
        },
    )
    val description = "$count. $state"
    Box(
        modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(enabled = clickable, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(1.851.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = rememberKudosNumber(heart.count),
                style = kudosText(10.sp, 14.811.sp),
                color = colors.onPrimary,
                maxLines = 1,
            )
            if (heart.pending) {
                CircularProgressIndicator(Modifier.size(14.dp), color = colors.tertiary, strokeWidth = 1.5.dp)
            } else {
                Image(
                    painter = painterResource(if (heart.hearted || !heart.enabled) R.drawable.kudos_ic_heart else R.drawable.kudos_ic_heart_outline),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    colorFilter = if (heart.enabled) null else ColorFilter.tint(colors.onSurfaceVariant),
                )
            }
        }
    }
}
