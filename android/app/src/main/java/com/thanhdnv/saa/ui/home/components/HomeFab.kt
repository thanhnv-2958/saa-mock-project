package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/**
 * Floating pill (node 6885:9058, 89x48, radius 100, gold with a gold glow): pen (opens Send Kudos) / S logo (opens the
 * Kudos feed). Both icons are 24; each half is its own tap target (40 wide, full pill height).
 */
@Composable
fun HomeFab(onPenClick: () -> Unit, onKudosClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .shadow(6.dp, CircleShape, ambientColor = colors.secondary, spotColor = Color.Black.copy(alpha = 0.25f))
            .clip(CircleShape)
            .background(colors.primary)
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FabAction(R.drawable.ic_pen, stringResource(R.string.a11y_home_fab_pen), onPenClick)
        Text(
            text = "/", // decoration only: not translated and hidden from TalkBack
            modifier = Modifier.width(9.dp).clearAndSetSemantics {},
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onPrimary,
        )
        FabAction(R.drawable.ic_kudos_logo_s, stringResource(R.string.a11y_home_fab_kudos), onKudosClick)
    }
}

@Composable
private fun FabAction(iconRes: Int, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxHeight().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(iconRes), contentDescription = description, modifier = Modifier.size(24.dp), tint = Color.Unspecified)
    }
}
