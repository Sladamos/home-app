package com.sladamos.scanner

import kotlin.math.floor

class CoverStraightening(corners: CoverCorners, private val coverSize: PhotoSize) {

    private val x0 = corners.topLeft.x.toDouble()
    private val y0 = corners.topLeft.y.toDouble()
    private val x1 = corners.topRight.x.toDouble()
    private val y1 = corners.topRight.y.toDouble()
    private val x2 = corners.bottomRight.x.toDouble()
    private val y2 = corners.bottomRight.y.toDouble()
    private val x3 = corners.bottomLeft.x.toDouble()
    private val y3 = corners.bottomLeft.y.toDouble()
    private val sumX = x0 - x1 + x2 - x3
    private val sumY = y0 - y1 + y2 - y3
    private val determinant = (x1 - x2) * (y3 - y2) - (x3 - x2) * (y1 - y2)
    private val g = if (determinant == 0.0) 0.0 else (sumX * (y3 - y2) - (x3 - x2) * sumY) / determinant
    private val h = if (determinant == 0.0) 0.0 else ((x1 - x2) * sumY - sumX * (y1 - y2)) / determinant
    private val a = x1 - x0 + g * x1
    private val b = x3 - x0 + h * x3
    private val d = y1 - y0 + g * y1
    private val e = y3 - y0 + h * y3

    fun photoPointOf(coverX: Float, coverY: Float): CornerPoint {
        val u = coverX.toDouble() / coverSize.width
        val v = coverY.toDouble() / coverSize.height
        val depth = g * u + h * v + 1
        val x = (a * u + b * v + x0) / depth
        val y = (d * u + e * v + y0) / depth
        return CornerPoint(x.toFloat(), y.toFloat())
    }

    fun straightened(photo: PixelGrid): PixelGrid {
        val width = coverSize.width
        val pixels = IntArray(width * coverSize.height) { index ->
            val source = photoPointOf(index % width + 0.5f, index / width + 0.5f)
            blended(photo, source)
        }
        return PixelGrid(width, coverSize.height, pixels)
    }

    private fun blended(photo: PixelGrid, point: CornerPoint): Int {
        val x = (point.x - 0.5f).coerceIn(0f, (photo.width - 1).toFloat())
        val y = (point.y - 0.5f).coerceIn(0f, (photo.height - 1).toFloat())
        val left = floor(x).toInt()
        val top = floor(y).toInt()
        val right = minOf(left + 1, photo.width - 1)
        val bottom = minOf(top + 1, photo.height - 1)
        val across = x - left
        val down = y - top
        val upper = mixed(photo.at(left, top), photo.at(right, top), across)
        val lower = mixed(photo.at(left, bottom), photo.at(right, bottom), across)
        return mixed(upper, lower, down)
    }

    private fun mixed(first: Int, second: Int, share: Float): Int {
        val red = channel(first, second, 16, share)
        val green = channel(first, second, 8, share)
        val blue = channel(first, second, 0, share)
        return (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
    }

    private fun channel(first: Int, second: Int, shift: Int, share: Float): Int {
        val from = (first shr shift) and 0xFF
        val to = (second shr shift) and 0xFF
        return Math.round(from + (to - from) * share)
    }
}
