package com.example.proje.platform

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

actual fun compressJpeg(bytes: ByteArray, maxDimension: Int, quality: Int): ByteArray? = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        null
    } else {
        val largest = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (largest / (sampleSize * 2) >= maxDimension) sampleSize *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        if (decoded == null) {
            null
        } else {
            val maxEdge = max(decoded.width, decoded.height)
            val scaled = if (maxEdge > maxDimension) {
                val ratio = maxDimension.toDouble() / maxEdge
                val w = max(1, (decoded.width * ratio).roundToInt())
                val h = max(1, (decoded.height * ratio).roundToInt())
                Bitmap.createScaledBitmap(decoded, w, h, true)
            } else {
                decoded
            }
            if (scaled !== decoded) decoded.recycle()
            val out = ByteArrayOutputStream()
            val ok = scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(1, 100), out)
            scaled.recycle()
            if (ok && out.size() > 0) out.toByteArray() else null
        }
    }
} catch (e: OutOfMemoryError) {
    println("ÖTS: Görsel sıkıştırılamadı (bellek yetersiz): $e")
    null
} catch (e: Exception) {
    println("ÖTS: Görsel sıkıştırılamadı: $e")
    null
}
