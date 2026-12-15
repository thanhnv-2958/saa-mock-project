package com.thanhdnv.saa.kudos.write

import kotlin.math.roundToInt

const val KUDO_IMAGE_MAX_EDGE_PX = 1920
const val KUDO_IMAGE_JPEG_QUALITY = 85

/** Turns a picked image (by URI string) into upload-ready JPEG bytes. Only the Android implementation parses the URI. */
fun interface KudosImageEncoder {
    /** Null = undecodable or too big to decode. */
    suspend fun encodeJpeg(uri: String): ByteArray?
}

/** Size after shrinking so the long edge is at most [maxEdge], keeping the ratio; never smaller than 1 px a side. */
internal fun scaledSize(width: Int, height: Int, maxEdge: Int = KUDO_IMAGE_MAX_EDGE_PX): Pair<Int, Int> {
    val w = width.coerceAtLeast(1)
    val h = height.coerceAtLeast(1)
    val longEdge = maxOf(w, h)
    if (longEdge <= maxEdge) return w to h
    val scale = maxEdge.toDouble() / longEdge
    return (w * scale).roundToInt().coerceAtLeast(1) to (h * scale).roundToInt().coerceAtLeast(1)
}
