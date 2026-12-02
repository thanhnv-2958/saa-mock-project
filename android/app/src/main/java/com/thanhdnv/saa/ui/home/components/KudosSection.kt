package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/** Sun* Kudos block (node 6885:9039, 24 between children): header, banner, "new in SAA 2025" note, "Chi tiết" button. */
@Composable
internal fun KudosSection(onDetailClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        HomeSectionHeader(
            eyebrow = stringResource(R.string.home_kudos_eyebrow),
            title = stringResource(R.string.home_kudos_title),
        )
        KudosBanner()
        KudosNote()
        HomeActionButton(
            label = stringResource(R.string.home_kudos_detail),
            onClick = onDetailClick,
            style = HomeButtonStyle.Filled,
            modifier = Modifier.size(width = 160.dp, height = 40.dp),
        )
    }
}

/**
 * Banner frame 335x145 (node 6885:9041; the art is 145.4 high), radius 4.65: dark artwork with the gold arc and the KUDOS
 * lock-up at x 195 (bias 0.797 of the free 217), centred vertically. The height is fixed: on a wider phone the width grows
 * but the section must keep the design's 145, or everything below it drifts down. The art is cropped, not stretched.
 */
@Composable
private fun KudosBanner() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(145.dp)
            .clip(RoundedCornerShape(4.653.dp)),
    ) {
        Image(
            painter = painterResource(R.drawable.home_kudos_banner_bg),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )
        Image(
            painter = painterResource(R.drawable.home_kudos_logo),
            contentDescription = stringResource(R.string.home_kudos_title),
            modifier = Modifier
                .align(BiasAlignment(horizontalBias = 0.797f, verticalBias = 0.004f))
                .size(width = 118.dp, height = 22.dp),
        )
    }
}

/** First line "ĐIỂM MỚI CỦA SAA 2025" (Medium) then the Light 14/20 paragraph, one text block of 9 lines. */
@Composable
private fun KudosNote() {
    val text = buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.Medium)) { append(stringResource(R.string.home_kudos_new_label)) }
        append("\n")
        append(stringResource(R.string.home_kudos_body))
    }
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodyMedium.fullLineBox(),
        color = MaterialTheme.colorScheme.onBackground,
    )
}
