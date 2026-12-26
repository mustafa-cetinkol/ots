package com.example.proje.platform

import org.jetbrains.skia.Color
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Surface
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Skia (masaüstü) ile görseli küçültüp JPEG'e sıkıştırır.
 * Web sürümü de benzer Skia yardımcısını kullanır.
 */
internal fun skiaCompressJpeg(bytes: ByteArray, maxDimension: Int, quality: Int): ByteArray? = try {
    val image = Image.makeFromEncoded(bytes)
    val srcW = image.width
    val srcH = image.height
    if (srcW <= 0 || srcH <= 0) {
        null
    } else {
        val largest = max(srcW, srcH)
        val scale = if (largest > maxDimension) maxDimension.toDouble() / largest else 1.0
        val dstW = max(1, (srcW * scale).roundToInt())
        val dstH = max(1, (srcH * scale).roundToInt())
        val surface = Surface.makeRasterN32Premul(dstW, dstH)
        val canvas = surface.canvas
        canvas.clear(Color.WHITE)
        if (scale != 1.0) {
            canvas.scale(scale.toFloat(), scale.toFloat())
        }
        canvas.drawImage(image, 0f, 0f)
        val snapshot = surface.makeImageSnapshot()
        val data = snapshot.encodeToData(EncodedImageFormat.JPEG, quality.coerceIn(1, 100))
        data?.bytes
    }
} catch (e: Exception) {
    println("ÖTS: Görsel sıkıştırılamadı: $e")
    null
}

actual fun compressJpeg(bytes: ByteArray, maxDimension: Int, quality: Int): ByteArray? =
    skiaCompressJpeg(bytes, maxDimension, quality)
