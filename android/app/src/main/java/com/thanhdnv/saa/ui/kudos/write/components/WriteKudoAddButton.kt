package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/** "Hashtag (Tối đa 5)": the part from the first "(" or "（" on is the grey [muted] limit hint, the rest keeps the text colour. */
internal fun writeKudoAddLabel(text: String, muted: Color): AnnotatedString {
    val cut = text.indexOfFirst { it == '(' || it == '（' }
    return buildAnnotatedString {
        if (cut < 0) {
            append(text)
        } else {
            append(text.substring(0, cut))
            withStyle(SpanStyle(color = muted)) { append(text.substring(cut)) }
        }
    }
}

/**
 * "+ Hashtag (Tối đa 5)" / "+ Image (Tối đa 5)" (6885:9969, 6885:9987): a 32 high white button, 0.447 border, 3.574 padding, the 16
 * plus in the border colour then the 12 / 16 label.
 */
@Composable
internal fun WriteKudoAddButton(
    label: String,
    tag: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier
            .height(32.dp)
            .background(Color.White, WriteKudoFieldShape)
            .border(WriteKudoHairline, colors.outline, WriteKudoFieldShape)
            .testTag(tag)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 3.574.dp),
        horizontalArrangement = Arrangement.spacedBy(1.787.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(R.drawable.write_kudo_ic_plus), contentDescription = null, modifier = Modifier.size(16.dp))
        Text(writeKudoAddLabel(label, colors.onSurfaceVariant), style = writeKudoText(), color = colors.onPrimary, maxLines = 1)
    }
}
