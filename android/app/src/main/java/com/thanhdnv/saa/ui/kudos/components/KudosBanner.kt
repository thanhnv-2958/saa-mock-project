package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.home.components.fullLineBox

/**
 * "mms_A_KV Kudos" (node 6885:9066, 221x67 at x 20, 8 apart): gold Medium 14/20 line over the 221x39 KUDOS lock-up (the Awards
 * drawable, same art). The design's 40 gap to the send field is split 36 + 4 because the field's touch target is 48.
 */
@Composable
internal fun KudosBanner(modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.kudos_banner_title),
            style = MaterialTheme.typography.labelLarge.fullLineBox(),
            color = MaterialTheme.colorScheme.primary,
        )
        Image(
            painter = painterResource(R.drawable.awards_kudos_logo),
            contentDescription = stringResource(R.string.home_kudos_title),
            modifier = Modifier.size(width = 221.dp, height = 39.dp),
        )
    }
}

/**
 * "mms_A.1_Button ghi nhận" (node 6885:9083, 335x40): 4 radius, 1 light-gold border, 10% gold fill, 10 padding, 24 pen + 8 +
 * Medium 14/20 label centred. Drawn 40 high inside a 48 high touch target (the 4 above and below come off the surrounding gaps).
 */
@Composable
internal fun KudosSendField(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .clip(shape)
                .background(colors.secondaryContainer)
                .border(1.dp, colors.outline, shape)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_pen),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                colorFilter = ColorFilter.tint(colors.onBackground),
            )
            Text(
                text = stringResource(R.string.kudos_send_prompt),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge.fullLineBox(),
                color = colors.onBackground,
                textAlign = TextAlign.Center,
            )
        }
    }
}
