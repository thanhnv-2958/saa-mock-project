package com.thanhdnv.saa.ui.awards.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.home.components.fullLineBox

/**
 * "mms_A_KV Kudos" (node 6885:10739, 221x67, 8 apart): gold Medium 14/20 line over the 221x39 KUDOS lock-up
 * (S mark 49x38 + word mark 163x39).
 */
@Composable
internal fun AwardsKudosBanner(modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.awards_kudos_banner_title),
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
