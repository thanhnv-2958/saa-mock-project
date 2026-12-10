package com.thanhdnv.saa.kudos

import kotlin.math.ceil
import kotlin.math.sqrt

/** Where one receiver name sits on the Spotlight board, as fractions (0..1, exclusive) of the board width and height. */
data class SpotlightPlacement(val id: String, val xFraction: Float, val yFraction: Float)

/**
 * Spotlight name layout (F005 ALG-002, BR-009): a grid with one cell per name and a fixed jitter inside the cell.
 * The jitter comes from an own 32-bit hash of `(seed, id)`, never from `kotlin.random`, so the same receivers give
 * the same board on every load and device. Fractions let the UI scale the board to any measured size.
 */
object SpotlightLayout {
    private const val JITTER = 0.4f // of one cell either side of its centre: a name never leaves its own cell
    private const val GOLDEN_GAMMA = 0x9E3779B9L
    private const val MIX_1 = 0x85EBCA6BL
    private const val MIX_2 = 0xC2B2AE35L
    private const val UNIT_BITS = 24
    private const val UNIT_RANGE = (1 shl UNIT_BITS).toFloat()

    /** One placement per receiver, in id order (the input is re-sorted by id, so the caller's order never matters). */
    fun layout(receiversSortedById: List<SpotlightReceiver>, seed: Int): List<SpotlightPlacement> {
        val receivers = receiversSortedById.sortedBy { it.id }
        val count = receivers.size
        if (count == 0) return emptyList()
        val cols = ceil(sqrt(count.toDouble())).toInt()
        val rows = ceil(count / cols.toDouble()).toInt()
        return receivers.mapIndexed { index, receiver ->
            var state = seed xor (receiver.id.hashCode() * GOLDEN_GAMMA.toInt())
            state = splitMix32(state)
            val jitterX = unit(state) * 2f - 1f
            state = splitMix32(state)
            val jitterY = unit(state) * 2f - 1f
            SpotlightPlacement(
                id = receiver.id,
                xFraction = ((index % cols) + 0.5f + jitterX * JITTER) / cols,
                yFraction = ((index / cols) + 0.5f + jitterY * JITTER) / rows,
            )
        }
    }

    // One splitmix32 step (golden-ratio increment + murmur3 finaliser), returned as the next state and the output.
    private fun splitMix32(input: Int): Int {
        var z = input + GOLDEN_GAMMA.toInt()
        z = (z xor (z ushr 16)) * MIX_1.toInt()
        z = (z xor (z ushr 13)) * MIX_2.toInt()
        return z xor (z ushr 16)
    }

    private fun unit(hash: Int): Float = (hash ushr (Int.SIZE_BITS - UNIT_BITS)) / UNIT_RANGE // 0 <= u < 1
}
