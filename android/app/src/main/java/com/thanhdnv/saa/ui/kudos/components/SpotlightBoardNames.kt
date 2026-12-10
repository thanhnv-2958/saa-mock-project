package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * The name field of the Spotlight board: every name (Bold 1.93/1.84, +0.06, white, as the miniature in nodes 6885:9104..) is centred
 * on `fraction x measured size`, inside a [graphicsLayer] that scales around the board centre and then translates by
 * [SpotlightTransformUi] (the caller clamps; at 1x it is the identity). Read as one block by the board's description, not name by name.
 */
@Composable
internal fun SpotlightBoardNames(names: List<SpotlightNameUi>, transform: SpotlightTransformUi, modifier: Modifier = Modifier) {
    val style = kudosText(1.931.sp, 1.845.sp, FontWeight.Bold, 0.06.sp)
    val color = MaterialTheme.colorScheme.onBackground
    Layout(
        content = { names.forEach { Text(it.name, style = style, color = color, maxLines = 1, softWrap = false) } },
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = transform.scale
                scaleY = transform.scale
                translationX = transform.offsetX
                translationY = transform.offsetY
            }
            .clearAndSetSemantics {},
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val placeables = measurables.map { it.measure(Constraints()) }
        layout(width, height) {
            placeables.forEachIndexed { index, placeable ->
                val name = names[index]
                placeable.place(
                    (name.xFraction * width - placeable.width / 2f).roundToInt(),
                    (name.yFraction * height - placeable.height / 2f).roundToInt(),
                )
            }
        }
    }
}
