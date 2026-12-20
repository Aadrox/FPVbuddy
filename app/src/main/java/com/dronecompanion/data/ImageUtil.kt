package com.dronecompanion.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.InputStream

object ImageUtil {

    /** Decodifica una imagen reduciéndola para que su lado mayor ronde [maxPx]. */
    fun decodeSampled(open: () -> InputStream?, maxPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return open()?.use { BitmapFactory.decodeStream(it, null, opts) }
    }
}
