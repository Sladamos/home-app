package com.sladamos.scanner

import kotlin.math.hypot

data class CornerPoint(val x: Float, val y: Float) {

    fun distanceTo(other: CornerPoint): Float {
        return hypot(x - other.x, y - other.y)
    }

    fun within(photoSize: PhotoSize): CornerPoint {
        return CornerPoint(x.coerceIn(0f, photoSize.width.toFloat()), y.coerceIn(0f, photoSize.height.toFloat()))
    }
}
