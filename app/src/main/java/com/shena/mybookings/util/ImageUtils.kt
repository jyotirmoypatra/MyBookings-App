package com.shena.mybookings.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import kotlin.math.max

/** Reads an image Uri, downscales it to [maxDim] px on the long edge, returns JPEG bytes. */
fun Context.readImageBytes(uri: Uri, maxDim: Int = 1024, quality: Int = 85): ByteArray? {
    return try {
        val original = contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it)
        } ?: return null
        val longEdge = max(original.width, original.height).coerceAtLeast(1)
        val scaled = if (longEdge > maxDim) {
            val ratio = maxDim.toFloat() / longEdge
            Bitmap.createScaledBitmap(
                original,
                (original.width * ratio).toInt().coerceAtLeast(1),
                (original.height * ratio).toInt().coerceAtLeast(1),
                true,
            )
        } else original
        ByteArrayOutputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.toByteArray()
        }
    } catch (e: Exception) {
        null
    }
}
