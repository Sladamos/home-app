package com.sladamos.scanner

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import kotlin.math.ceil
import kotlin.math.floor

class CoverPhotos(private val coverSize: CoverSize) {

    private val jpegQuality = 85

    fun straightened(coverEdit: CoverEdit): Bitmap {
        val corners = coverEdit.corners
        val straight = corners.straightSize()
        val size = coverSize.scaled(straight.width, straight.height)
        val photo = coverEdit.photo
        val points = corners.points()
        val left = floor(points.minOf { point -> point.x }).toInt().coerceIn(0, photo.width - 1)
        val top = floor(points.minOf { point -> point.y }).toInt().coerceIn(0, photo.height - 1)
        val right = ceil(points.maxOf { point -> point.x }).toInt().coerceIn(left + 1, photo.width)
        val bottom = ceil(points.maxOf { point -> point.y }).toInt().coerceIn(top + 1, photo.height)
        val areaWidth = right - left
        val areaHeight = bottom - top
        val area = IntArray(areaWidth * areaHeight)
        photo.getPixels(area, 0, areaWidth, left, top, areaWidth, areaHeight)
        val cornersInArea = corners.mapped { point -> CornerPoint(point.x - left, point.y - top) }
        val straightening = CoverStraightening(cornersInArea, size)
        val cover = straightening.straightened(PixelGrid(areaWidth, areaHeight, area))
        return Bitmap.createBitmap(cover.pixels, cover.width, cover.height, Bitmap.Config.ARGB_8888)
    }

    fun jpegOf(cover: Bitmap): ByteArray {
        val output = ByteArrayOutputStream()
        cover.compress(Bitmap.CompressFormat.JPEG, jpegQuality, output)
        return output.toByteArray()
    }
}
