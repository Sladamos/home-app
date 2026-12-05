package com.sladamos.scanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import java.io.ByteArrayOutputStream

class CoverPhotos(private val coverSize: CoverSize) {

    private val jpegQuality = 85
    private val cornerCount = 4

    fun straightened(coverEdit: CoverEdit): Bitmap {
        val corners = coverEdit.corners
        val straight = corners.straightSize()
        val size = coverSize.scaled(straight.width, straight.height)
        val width = size.width.toFloat()
        val height = size.height.toFloat()
        val photoCorners = corners.points().flatMap { corner -> listOf(corner.x, corner.y) }.toFloatArray()
        val coverCorners = floatArrayOf(0f, 0f, width, 0f, width, height, 0f, height)
        val straightening = Matrix()
        straightening.setPolyToPoly(photoCorners, 0, coverCorners, 0, cornerCount)
        val cover = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
        Canvas(cover).drawBitmap(coverEdit.photo, straightening, Paint(Paint.FILTER_BITMAP_FLAG))
        return cover
    }

    fun jpegOf(cover: Bitmap): ByteArray {
        val output = ByteArrayOutputStream()
        cover.compress(Bitmap.CompressFormat.JPEG, jpegQuality, output)
        return output.toByteArray()
    }
}
