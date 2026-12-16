package com.karim_eg.apkInstaller

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap

/** Draws a drawable into a bitmap the Compose UI can show. Returns null when the drawable can't be drawn. */
internal fun Drawable.toImageBitmapOrNull(size: Int = 192): ImageBitmap? = try {
    val w = if (intrinsicWidth > 0) intrinsicWidth.coerceAtMost(size) else size
    val h = if (intrinsicHeight > 0) intrinsicHeight.coerceAtMost(size) else size
    val bitmap: Bitmap = createBitmap(w, h)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, w, h)
    draw(canvas)
    bitmap.asImageBitmap()
} catch (_: Exception) {
    null
}
