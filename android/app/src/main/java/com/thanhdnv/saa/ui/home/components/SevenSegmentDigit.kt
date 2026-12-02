package com.thanhdnv.saa.ui.home.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp

/*
 * The design sets the countdown in the "Digital Numbers" font, which is not bundled. Each glyph is a seven-segment
 * outline, so the digits are drawn from the exact segment polygons of the design (node 6885:8991 "0"/"2" glyph paths),
 * expressed in the 32x56 tile space. This also gives "-" for the blank state.
 */
private const val TILE_W = 32f

private val SegmentA = floatArrayOf(8.835f, 13.304f, 23.139f, 13.304f, 19.971f, 16.76f, 12.131f, 16.76f)
private val SegmentB = floatArrayOf(24.099f, 14.68f, 24.099f, 28.984f, 20.643f, 25.88f, 20.643f, 17.976f)
private val SegmentC = floatArrayOf(24.195f, 44.408f, 20.739f, 41.112f, 20.739f, 33.24f, 24.195f, 30.104f)
private val SegmentD = floatArrayOf(8.867f, 45.816f, 12.163f, 42.36f, 20.067f, 42.36f, 23.171f, 45.816f)
private val SegmentE = floatArrayOf(7.907f, 30.104f, 11.363f, 33.432f, 11.363f, 41.272f, 7.907f, 44.408f)
private val SegmentF = floatArrayOf(7.811f, 28.984f, 7.811f, 14.68f, 11.267f, 17.784f, 11.267f, 25.72f)
private val SegmentG = floatArrayOf(11.619f, 31.256f, 9.347f, 29.496f, 11.619f, 27.8f, 20.355f, 27.8f, 22.595f, 29.496f, 20.355f, 31.256f)

private val SegmentShapes = mapOf(
    'A' to SegmentA, 'B' to SegmentB, 'C' to SegmentC, 'D' to SegmentD,
    'E' to SegmentE, 'F' to SegmentF, 'G' to SegmentG,
)

private val LitSegments = mapOf(
    '0' to "ABCDEF", '1' to "BC", '2' to "ABGED", '3' to "ABGCD", '4' to "FGBC",
    '5' to "AFGCD", '6' to "AFGEDC", '7' to "ABC", '8' to "ABCDEFG", '9' to "ABCDFG",
    '-' to "G",
)

/** One countdown digit tile (32x56): translucent rounded plate with a 0.5 border and the seven-segment glyph. */
@Composable
internal fun CountdownDigitTile(char: Char, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val plate = RoundedCornerShape(8.dp)
    Box(modifier.size(width = 32.dp, height = 56.dp)) {
        Box(
            Modifier
                .size(width = 32.dp, height = 56.dp)
                .alpha(0.5f)
                .background(Brush.verticalGradient(listOf(colors.onBackground, colors.onBackground.copy(alpha = 0.10f))), plate)
                .border(0.5.dp, colors.primary, plate),
        )
        SevenSegmentGlyph(char, colors.onBackground)
    }
}

@Composable
private fun SevenSegmentGlyph(char: Char, color: Color) {
    val lit = LitSegments[char].orEmpty()
    Canvas(Modifier.size(width = 32.dp, height = 56.dp)) {
        val scale = size.width / TILE_W
        lit.forEach { segment ->
            val points = SegmentShapes.getValue(segment)
            val path = Path().apply {
                moveTo(points[0] * scale, points[1] * scale)
                for (i in 2 until points.size step 2) lineTo(points[i] * scale, points[i + 1] * scale)
                close()
            }
            drawPath(path, color)
        }
    }
}
