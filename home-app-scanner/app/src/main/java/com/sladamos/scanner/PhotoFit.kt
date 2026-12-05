package com.sladamos.scanner

import kotlin.math.min

class PhotoFit(photoSize: PhotoSize, boxWidth: Float, boxHeight: Float) {

    val scale = min(boxWidth / photoSize.width, boxHeight / photoSize.height)
    val width = photoSize.width * scale
    val height = photoSize.height * scale
    val left = (boxWidth - width) / 2
    val top = (boxHeight - height) / 2

    fun onScreen(point: CornerPoint): CornerPoint {
        return CornerPoint(left + point.x * scale, top + point.y * scale)
    }

    fun inPhoto(point: CornerPoint): CornerPoint {
        return CornerPoint((point.x - left) / scale, (point.y - top) / scale)
    }
}
