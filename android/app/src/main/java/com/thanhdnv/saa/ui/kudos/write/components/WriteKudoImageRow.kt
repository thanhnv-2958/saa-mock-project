package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/**
 * "mms_F_Img" (6885:9976): the label "Image" (14 regular, no required mark) and, 12 right of it, the 32 x 32 tiles (4 apart, up to 5)
 * with the "+ Image (Tối đa 5)" button 8 under them (hidden at 5, [WriteKudoScreenUi.canAddImage]). [thumbnail] draws each photo.
 */
@Composable
internal fun WriteKudoImageRow(ui: WriteKudoScreenUi, actions: WriteKudoActions, thumbnail: WriteKudoThumbnail) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        WriteKudoLabel(stringResource(R.string.write_kudo_image_label), required = false, weight = FontWeight.Normal)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (ui.imageUris.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ui.imageUris.forEachIndexed { index, uri ->
                        WriteKudoImageTile(index + 1, uri, ui.locked, thumbnail) { actions.onRemoveImage(index) }
                    }
                }
            }
            if (ui.canAddImage) {
                WriteKudoAddButton(
                    label = stringResource(R.string.write_kudo_image_add),
                    tag = "writeKudoImageAdd",
                    enabled = !ui.locked,
                    onClick = actions.onAddImageTap,
                )
            }
        }
    }
}

/**
 * "mms_F.2_Image" (6885:9982): a 32 x 32 tile (0.447 border, rounded) with the 8 x 8 red remove badge centred on its top-right corner,
 * so half of it hangs outside. The badge is drawn there; the tap target is the 24 x 24 corner of the tile (the part outside the tile
 * cannot receive touches), tagged `writeKudoImageRemove:<n>`.
 */
@Composable
private fun WriteKudoImageTile(position: Int, uri: String, locked: Boolean, thumbnail: WriteKudoThumbnail, onRemove: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = WriteKudoFieldShape
    val removeLabel = stringResource(R.string.a11y_write_kudo_remove_image, position)
    Box(Modifier.size(32.dp).testTag("writeKudoImage:$position")) {
        Box(
            Modifier
                .matchParentSize()
                .clip(shape)
                .background(colors.surfaceBright)
                .border(WriteKudoHairline, colors.primary, shape),
        ) {
            thumbnail(uri, Modifier.matchParentSize())
        }
        Image(
            painter = painterResource(R.drawable.write_kudo_ic_remove_image),
            contentDescription = null,
            modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).size(8.dp),
        )
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .size(24.dp)
                .testTag("writeKudoImageRemove:$position")
                .semantics { contentDescription = removeLabel }
                .clickable(enabled = !locked, role = Role.Button, onClick = onRemove),
        )
    }
}
