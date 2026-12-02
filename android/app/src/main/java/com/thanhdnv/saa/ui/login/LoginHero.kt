package com.thanhdnv.saa.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/** "ROOT FURTHER" key-art logo (node 6885:8967, 247x109) and the intro description (node 6885:8968, 335 wide). */
@Composable
internal fun LoginHero(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Image(
            painter = painterResource(R.drawable.login_logo_root_further),
            contentDescription = stringResource(R.string.login_brand_root_further),
            modifier = Modifier.size(width = 247.dp, height = 109.dp),
            contentScale = ContentScale.FillBounds,
        )
        Spacer(Modifier.height(32.dp))
        Text(
            text = stringResource(R.string.login_description),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Start,
        )
    }
}
