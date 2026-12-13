package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thanhdnv.saa.R

/** Room the not-found text gets, as the spinner of the other states (300): the page does not jump and a pull still has a body to start on. */
internal val DetailStateHeight = 300.dp

/** E17: "Kudos này không còn tồn tại." centred in the card area. No design: 14/20 Regular in the page's text colour (RISK-10). */
@Composable
internal fun KudoDetailNotFound(modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().heightIn(min = DetailStateHeight).padding(horizontal = 20.dp).testTag("kudoDetailNotFound"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.kudo_detail_not_found),
            style = kudosText(14.sp, 20.sp),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
    }
}
