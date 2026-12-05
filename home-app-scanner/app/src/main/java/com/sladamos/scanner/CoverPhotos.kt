package com.sladamos.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.IOException

class CoverPhotos(private val context: Context, private val coverSize: CoverSize) {

    private val jpegQuality = 85

    fun jpegOf(uri: Uri): ByteArray? {
        return try {
            val bounds = boundsOf(uri) ?: return null
            val decoded = decoded(uri, coverSize.sampleOf(bounds.width, bounds.height)) ?: return null
            val size = coverSize.scaled(decoded.width, decoded.height)
            val scaled = Bitmap.createScaledBitmap(decoded, size.width, size.height, true)
            val output = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality, output)
            output.toByteArray()
        } catch (unreadable: IOException) {
            null
        }
    }

    private fun boundsOf(uri: Uri): PhotoSize? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input -> BitmapFactory.decodeStream(input, null, options) }
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            return null
        }
        return PhotoSize(options.outWidth, options.outHeight)
    }

    private fun decoded(uri: Uri, sample: Int): Bitmap? {
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, options)
        }
    }
}
