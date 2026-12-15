package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

internal val WriteKudoHashtagPickerWidth = 180.dp

/**
 * "mms_E_Hashtag" (6885:9936): the label "Hashtag *" and, 12 right of it, the group (6885:9940) of chips "#NAME x" and the
 * "+ Hashtag (Tối đa 5)" button (hidden at 5, [WriteKudoScreenUi.canAddHashtag]) flowing at 4 apart. The picker (E15) hangs under
 * the button. The error sits under the group.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WriteKudoHashtagRow(ui: WriteKudoScreenUi, actions: WriteKudoActions) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        WriteKudoLabel(stringResource(R.string.write_kudo_hashtag_label), required = true)
        Column(Modifier.weight(1f)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ui.hashtags.forEach { WriteKudoHashtagChip(it, ui.locked, actions.onRemoveHashtag) }
                if (ui.canAddHashtag) {
                    Box {
                        WriteKudoAddButton(
                            label = stringResource(R.string.write_kudo_hashtag_add),
                            tag = "writeKudoHashtagAdd",
                            enabled = !ui.locked,
                            onClick = actions.onAddHashtagTap,
                        )
                        ui.hashtagPicker?.let { picker ->
                            WriteKudoPickerMenu(
                                picker = picker,
                                anchorHeight = 32.dp,
                                width = WriteKudoHashtagPickerWidth,
                                focusable = true,
                                emptyText = null,
                                onDismiss = actions.onHashtagPickerDismiss,
                            ) { hashtag -> WriteKudoHashtagOption(hashtag) { actions.onHashtagPicked(hashtag.id) } }
                        }
                    }
                }
            }
            WriteKudoFieldError(WriteKudoFieldUi.Hashtags, ui.errors)
        }
    }
}

/**
 * A chosen hashtag (6885:9951): 32 high white chip, 0.447 border, 3.574 padding, "#NAME" 12 / 16 then the 16 x. The remove target is
 * the x with its two paddings, 23 x 32 (the chip keeps the design size).
 */
@Composable
private fun WriteKudoHashtagChip(hashtag: WriteKudoHashtagUi, locked: Boolean, onRemove: (id: String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val removeLabel = stringResource(R.string.a11y_write_kudo_remove_hashtag, hashtag.name)
    Row(
        Modifier
            .height(32.dp)
            .background(Color.White, WriteKudoFieldShape)
            .border(WriteKudoHairline, colors.outline, WriteKudoFieldShape)
            .testTag("writeKudoHashtagChip:${hashtag.id}")
            .padding(start = 3.574.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("#${hashtag.name}", style = writeKudoText(), color = colors.onPrimary, maxLines = 1)
        Box(
            Modifier
                .fillMaxHeight()
                .width(23.148.dp)
                .semantics { contentDescription = removeLabel }
                .clickable(enabled = !locked, role = Role.Button) { onRemove(hashtag.id) },
            contentAlignment = Alignment.CenterEnd,
        ) {
            Image(
                painter = painterResource(R.drawable.kudos_ic_close),
                contentDescription = null,
                modifier = Modifier.padding(end = 3.574.dp).size(16.dp),
                colorFilter = ColorFilter.tint(colors.onPrimary),
            )
        }
    }
}

/** One row of the hashtag dropdown: "#name". */
@Composable
internal fun WriteKudoHashtagOption(hashtag: WriteKudoHashtagUi, onPicked: () -> Unit) {
    WriteKudoPickerRow("writeKudoHashtagOption:${hashtag.id}", onPicked) {
        Text("#${hashtag.name}", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
