package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thanhdnv.saa.R

private const val TOP_BAR_OPACITY = 0.9f

/**
 * "TopNavigation" (node 6891:16000, 375x89, opacity 0.9): status bar (the system inset, [statusBarHeight]) over the 42 content row with
 * the 24 back icon at x 7 and the centred "All Kudos" title (17/24 Medium, +0.5, white). The bar is a vertical fade of the page colour:
 * solid at the top, 0.30 at 76.44 %, then down to clear at the bottom edge, so cards scrolling under it dim out.
 * The row is 48 high (touch target; the design's 42) and the back target is 48x48 with the icon centred in it, so the icon sits 5 right of
 * the design's x 7. [title] defaults to "All Kudos"; the Kudo detail screen ("[iOS] Sun*Kudos_View kudo", same bar) passes "Kudo".
 */
@Composable
internal fun AllKudosTopBar(
    statusBarHeight: Dp,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.kudos_all_screen_title),
) {
    val base = MaterialTheme.colorScheme.background
    val fade = Brush.verticalGradient(
        0f to base,
        0.7644f to base.copy(alpha = 0.30f),
        0.8462f to base.copy(alpha = 0.20f),
        0.8870f to base.copy(alpha = 0.15f),
        0.9279f to base.copy(alpha = 0.10f),
        0.9639f to base.copy(alpha = 0.05f),
        1f to base.copy(alpha = 0f),
    )
    Column(modifier.fillMaxWidth().background(fade, alpha = TOP_BAR_OPACITY)) {
        Spacer(Modifier.height(statusBarHeight))
        Box(Modifier.fillMaxWidth().height(48.dp)) {
            Box(
                Modifier
                    .size(48.dp)
                    .align(Alignment.CenterStart)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.kudos_ic_chevron_left),
                    contentDescription = stringResource(R.string.a11y_all_kudos_back),
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = title,
                modifier = Modifier.align(Alignment.Center).semantics { heading() },
                style = kudosText(17.sp, 24.sp, FontWeight.Medium, 0.5.sp),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
        }
    }
}
