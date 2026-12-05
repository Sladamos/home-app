package com.sladamos.scanner

import kotlin.math.max
import kotlin.math.roundToInt

data class CoverCorners(
    val topLeft: CornerPoint,
    val topRight: CornerPoint,
    val bottomRight: CornerPoint,
    val bottomLeft: CornerPoint,
) {

    constructor(photoSize: PhotoSize) : this(
        CornerPoint(photoSize.width * 0.1f, photoSize.height * 0.1f),
        CornerPoint(photoSize.width * 0.9f, photoSize.height * 0.1f),
        CornerPoint(photoSize.width * 0.9f, photoSize.height * 0.9f),
        CornerPoint(photoSize.width * 0.1f, photoSize.height * 0.9f),
    )

    fun points(): List<CornerPoint> {
        return listOf(topLeft, topRight, bottomRight, bottomLeft)
    }

    fun mapped(change: (CornerPoint) -> CornerPoint): CoverCorners {
        return CoverCorners(change(topLeft), change(topRight), change(bottomRight), change(bottomLeft))
    }

    fun nearest(point: CornerPoint, reach: Float): Int? {
        val distances = points().map { corner -> corner.distanceTo(point) }
        val closest = distances.indices.minBy { index -> distances[index] }
        return if (distances[closest] <= reach) closest else null
    }

    fun moved(index: Int, point: CornerPoint, photoSize: PhotoSize): CoverCorners {
        val inside = point.within(photoSize)
        return when (index) {
            0 -> copy(topLeft = inside)
            1 -> copy(topRight = inside)
            2 -> copy(bottomRight = inside)
            else -> copy(bottomLeft = inside)
        }
    }

    fun straightSize(): PhotoSize {
        val width = max(topLeft.distanceTo(topRight), bottomLeft.distanceTo(bottomRight))
        val height = max(topLeft.distanceTo(bottomLeft), topRight.distanceTo(bottomRight))
        return PhotoSize(max(1, width.roundToInt()), max(1, height.roundToInt()))
    }
}
