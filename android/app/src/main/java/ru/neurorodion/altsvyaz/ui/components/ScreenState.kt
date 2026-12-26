package ru.neurorodion.altsvyaz.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Session

@Composable
fun rememberSession(context: Context): Session = remember(context) {
    val s = try { Session(context) } catch (_: Throwable) { Session(context.applicationContext) }
    try { s.ensureDeviceIdentity() } catch (_: Throwable) { }
    s
}

@Composable
fun rememberRepository(session: Session): NetworkRepository = remember(session) {
    try { NetworkRepository(session) } catch (_: Throwable) { NetworkRepository(session) }
}

private fun exifOrientation(context: Context, uri: Uri): Int {
    return try {
        val input = context.contentResolver.openInputStream(uri) ?: return android.graphics.Matrix().let { 0 }
        val exif = android.media.ExifInterface(input)
        input.close()
        val orientation = exif.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)
        when (orientation) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    } catch (e: Exception) { 0 }
}

fun loadImageFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val bmp = BitmapFactory.decodeStream(input) ?: return null
            val degrees = exifOrientation(context, uri)
            if (degrees == 0) return bmp
            val matrix = android.graphics.Matrix().apply { postRotate(degrees.toFloat()) }
            Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true).also { if (it !== bmp) bmp.recycle() }
        }
    } catch (e: Exception) { null }
}

fun centerCrop(src: Bitmap): Bitmap {
    val size = minOf(src.width, src.height)
    val left = (src.width - size) / 2
    val top = (src.height - size) / 2
    if (left == 0 && top == 0 && size == src.width) return src
    return Bitmap.createBitmap(src, left, top, size, size)
}

fun scaleTo256(src: Bitmap): Bitmap = Bitmap.createScaledBitmap(src, 256, 256, true)

fun compressJpeg(src: Bitmap, quality: Int = 85): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    src.compress(Bitmap.CompressFormat.JPEG, quality, out)
    return out.toByteArray()
}

fun decodeBase64Image(dataUriOrBase64: String?): Bitmap? {
    if (dataUriOrBase64.isNullOrBlank()) return null
    return try {
        var s = dataUriOrBase64.trim()
        if (s.startsWith("data:") && "," in s) s = s.substringAfter(",")
        if (s.length > 100 && Regex("^[A-Za-z0-9+/=\r\n]+$").matches(s)) {
            val raw = Base64.decode(s, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(raw, 0, raw.size)
        } else null
    } catch (e: Exception) { null }
}
