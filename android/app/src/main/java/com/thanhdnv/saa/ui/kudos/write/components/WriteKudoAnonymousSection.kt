package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/** Height of the tap target of the anonymous row: the design row is 24, the whole row toggles and is at least 48. */
internal val WriteKudoAnonymousRowHeight = 48.dp

/**
 * "mms_G_Gửi ẩn danh" (6885:9993): the 24 x 24 checkbox (white, 1 border in the border colour, 4 radius; when on a 16 x 16 square of
 * the border colour with 2 radius inside) and the 12 / 16 grey label 8 right of it. The whole row is one toggle (checkbox role).
 */
@Composable
internal fun WriteKudoAnonymousRow(ui: WriteKudoScreenUi, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = WriteKudoAnonymousRowHeight)
            .testTag("writeKudoAnonymous")
            .toggleable(value = ui.isAnonymous, enabled = !ui.locked, role = Role.Checkbox, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .background(Color.White, RoundedCornerShape(4.dp))
                .border(1.dp, colors.outline, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (ui.isAnonymous) {
                Box(Modifier.size(16.dp).background(colors.outline, RoundedCornerShape(2.dp)))
            }
        }
        Text(
            text = stringResource(R.string.write_kudo_anonymous_label),
            modifier = Modifier.weight(1f),
            style = writeKudoText(),
            color = colors.onSurfaceVariant,
        )
    }
}
