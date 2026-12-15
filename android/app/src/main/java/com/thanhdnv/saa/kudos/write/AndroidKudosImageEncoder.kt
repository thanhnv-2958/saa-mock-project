package com.thanhdnv.saa.kudos.write

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import androidx.core.net.toUri
import java.io.ByteArrayOutputStream
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Decodes a picked image at no more than [KUDO_IMAGE_MAX_EDGE_PX] on its long edge and re-encodes it as JPEG
 * ([KUDO_IMAGE_JPEG_QUALITY]); re-encoding also drops EXIF (location). Any failure, including out-of-memory on a huge
 * photo, answers null so the caller counts one failed image instead of crashing.
 *
 * API 28+ uses [ImageDecoder] (target-size decode, applies EXIF rotation, reads HEIC/WebP/GIF first frame). API 26-27
 * uses [BitmapFactory] with `inSampleSize`: EXIF rotation is not applied there (accepted, phase 04 risk table).
 */
class AndroidKudosImageEncoder(
    private val contentResolver: ContentResolver,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : KudosImageEncoder {
    override suspend fun encodeJpeg(uri: String): ByteArray? = withContext(dispatcher) {
        try {
            val parsed = uri.toUri()
            val bitmap = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) decodeWithImageDecoder(parsed) else decodeWithFactory(parsed))
                ?: return@withContext null
            val flat = bitmap.onWhite()
            try {
                ByteArrayOutputStream().also { flat.compress(Bitmap.CompressFormat.JPEG, KUDO_IMAGE_JPEG_QUALITY, it) }.toByteArray()
            } finally {
                flat.recycle()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Image encode failed: ${e.javaClass.simpleName}")
            null
        } catch (e: OutOfMemoryError) {
            Log.w(TAG, "Image encode ran out of memory")
            null
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeWithImageDecoder(uri: Uri): Bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { decoder, info, _ ->
            val (w, h) = scaledSize(info.size.width, info.size.height)
            decoder.setTargetSize(w, h)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE // a hardware bitmap cannot be compressed
        }

    private fun decodeWithFactory(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        // Largest power of two that still leaves the long edge at or above the limit, so the exact scale only shrinks.
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= KUDO_IMAGE_MAX_EDGE_PX) sample *= 2
        val decoded = contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val (w, h) = scaledSize(decoded.width, decoded.height)
        if (w == decoded.width && h == decoded.height) return decoded
        return decoded.scale(w, h).also { if (it !== decoded) decoded.recycle() }
    }

    /** JPEG has no alpha: a transparent PNG/WebP would turn black, so draw it over white first. */
    private fun Bitmap.onWhite(): Bitmap {
        if (!hasAlpha()) return this
        val flat = createBitmap(width, height)
        Canvas(flat).apply {
            drawColor(Color.WHITE)
            drawBitmap(this@onWhite, 0f, 0f, null)
        }
        recycle()
        return flat
    }

    private companion object {
        const val TAG = "KudosImageEncoder"
    }
}
