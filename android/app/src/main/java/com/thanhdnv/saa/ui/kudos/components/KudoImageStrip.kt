package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

private val TileSize = 32.dp
private val TileGap = 4.dp
private val TouchHeight = 48.dp
private val TileShape = RoundedCornerShape(1.79.dp)

/**
 * The image strip of "[iOS] Sun*Kudos_View kudo" (frame "list" 6885:10168, "mms_F.2_Image" x 5 at 6885:10169..10173): tiles 32 x 32 (the
 * photo, radius 1.79, 0.5 border in the card's light gold #FFEA9E: node I6885:10169;122:5609) 36 apart, so 4 between them, from the
 * left of the message box, in `position` order; 0 images draw nothing at all. The design's frame "Action" (46.3 tiles, 8.8 apart) is a
 * hidden alternate that the reference PNG does not show, and the red delete badges of both are edit-mode only.
 *
 * Touch: each tile is a 36 x 48 target (tile + its 4 gap, centred in 48 high) and the 8 above and below the 32 tile are the design's
 * own gaps to the message box and the hashtags, so the strip is as tall as the design leaves it (8 + 32 + 8) and the drawn tile is
 * not enlarged. A tile is the grey ([tileGrey]) with the image drawn on top by [imageContent]; a missing or failed image leaves the
 * grey. A tap opens the viewer on that image ([onOpen], 0-based). Test tags: `kudoDetailImage:<position>` (1-based).
 */
@Composable
internal fun KudoImageStrip(
    images: List<KudoImageUi>,
    imageContent: KudoImageContent,
    onOpen: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (images.isEmpty()) return
    Row(modifier.fillMaxWidth()) {
        images.forEachIndexed { index, image ->
            val description = stringResource(R.string.a11y_kudo_image, index + 1, images.size)
            Box(
                Modifier
                    .size(width = TileSize + TileGap, height = TouchHeight)
                    .clickable(role = Role.Button, onClick = { onOpen(index) })
                    .semantics { contentDescription = description }
                    .testTag("kudoDetailImage:${index + 1}"),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    Modifier
                        .size(TileSize)
                        .clip(TileShape)
                        .background(tileGrey())
                        .border(0.5.dp, MaterialTheme.colorScheme.primary, TileShape),
                ) {
                    imageContent(image.storagePath, ContentScale.Crop, Modifier.matchParentSize())
                }
            }
        }
    }
}

/** The grey of an image that is still loading or failed (BR-017): the design has none (the tiles are photos), so the app's muted grey. */
@Composable
internal fun tileGrey() = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
