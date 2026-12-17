package com.shena.mybookings.util

import android.content.Context
import java.io.File

/**
 * Stores branding images (business logo, profile photo) in the app's private internal storage.
 *
 * The app runs on Firebase's free (Spark) plan, which has no Cloud Storage, so branding images
 * live on the device only. We keep a single file per [key] and return its absolute path — which
 * Coil (in the app UI) and the invoice renderer both load directly, so the same logo appears
 * across the app and on every bill.
 */
object LocalImageStore {
    private const val DIR = "branding"

    /** Writes [bytes] as the image for [key] (e.g. "logo", "profile") and returns the absolute path. */
    fun save(context: Context, key: String, bytes: ByteArray): String {
        val dir = File(context.filesDir, DIR).apply { mkdirs() }
        // Drop any previous image for this key so old files don't pile up.
        dir.listFiles { f -> f.name.startsWith("${key}_") }?.forEach { it.delete() }
        val file = File(dir, "${key}_${System.currentTimeMillis()}.jpg")
        file.writeBytes(bytes)
        return file.absolutePath
    }
}
