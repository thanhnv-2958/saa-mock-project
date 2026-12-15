package com.thanhdnv.saa.kudos.write

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Real decode/encode on the device: generated files, no network. JVM tests cover the pure sizing (KudosImageScalingTest). */
class AndroidKudosImageEncoderTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val encoder = AndroidKudosImageEncoder(context.contentResolver)
    private val files = mutableListOf<File>()

    @After
    fun cleanUp() = files.forEach { it.delete() }

    private fun file(name: String, write: (File) -> Unit): String {
        val f = File(context.cacheDir, "kudos-encoder-$name").also(files::add)
        write(f)
        return Uri.fromFile(f).toString()
    }

    private fun imageFile(name: String, width: Int, height: Int, format: Bitmap.CompressFormat, config: Bitmap.Config = Bitmap.Config.RGB_565, fill: Int = Color.RED): String {
        val bitmap = Bitmap.createBitmap(width, height, config)
        Canvas(bitmap).drawColor(fill)
        return file(name) { f -> f.outputStream().use { bitmap.compress(format, 100, it) } }.also { bitmap.recycle() }
    }

    private fun bounds(bytes: ByteArray) = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        .also { BitmapFactory.decodeByteArray(bytes, 0, bytes.size, it) }

    private fun assertJpeg(bytes: ByteArray?): ByteArray {
        assertNotNull("encoder returned null", bytes)
        assertEquals(0xFF.toByte(), bytes!![0])
        assertEquals(0xD8.toByte(), bytes[1])
        assertEquals(0xFF.toByte(), bytes[2])
        assertEquals("image/jpeg", bounds(bytes).outMimeType)
        return bytes
    }

    @Test
    fun a_4000_by_3000_png_becomes_a_1920_by_1440_jpeg() = runBlocking {
        val out = assertJpeg(encoder.encodeJpeg(imageFile("big.png", 4000, 3000, Bitmap.CompressFormat.PNG)))
        val b = bounds(out)
        assertEquals(1920, b.outWidth)
        assertEquals(1440, b.outHeight)
    }

    @Test
    fun a_4000_by_3000_webp_becomes_a_jpeg_within_the_limit() = runBlocking {
        val webp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
        val b = bounds(assertJpeg(encoder.encodeJpeg(imageFile("big.webp", 4000, 3000, webp))))
        assertTrue("long edge ${maxOf(b.outWidth, b.outHeight)}", maxOf(b.outWidth, b.outHeight) <= KUDO_IMAGE_MAX_EDGE_PX)
        assertEquals(1920, maxOf(b.outWidth, b.outHeight))
    }

    @Test
    fun an_image_within_the_limit_keeps_its_size() = runBlocking {
        val b = bounds(assertJpeg(encoder.encodeJpeg(imageFile("small.png", 800, 600, Bitmap.CompressFormat.PNG))))
        assertEquals(800, b.outWidth)
        assertEquals(600, b.outHeight)
    }

    @Test
    fun a_transparent_png_is_flattened_onto_white_not_black() = runBlocking {
        val out = assertJpeg(encoder.encodeJpeg(imageFile("clear.png", 64, 64, Bitmap.CompressFormat.PNG, Bitmap.Config.ARGB_8888, Color.TRANSPARENT)))
        val pixel = BitmapFactory.decodeByteArray(out, 0, out.size).getPixel(32, 32)
        assertTrue("pixel was #${Integer.toHexString(pixel)}", Color.red(pixel) > 240 && Color.green(pixel) > 240 && Color.blue(pixel) > 240)
    }

    @Test
    fun corrupt_bytes_answer_null() = runBlocking {
        assertNull(encoder.encodeJpeg(file("corrupt.png") { it.writeBytes(ByteArray(2048) { i -> (i * 31).toByte() }) }))
    }

    @Test
    fun a_missing_file_answers_null() = runBlocking {
        assertNull(encoder.encodeJpeg(Uri.fromFile(File(context.cacheDir, "kudos-encoder-missing.png")).toString()))
    }
}
