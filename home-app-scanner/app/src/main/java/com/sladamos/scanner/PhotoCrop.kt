package com.sladamos.scanner

import kotlin.math.roundToInt

class PhotoCrop {

    fun centered(photoSize: PhotoSize, aspect: Float): PhotoArea {
        val photoAspect = photoSize.width.toFloat() / photoSize.height
        if (photoAspect > aspect) {
            val width = (photoSize.height * aspect).roundToInt().coerceIn(1, photoSize.width)
            return PhotoArea((photoSize.width - width) / 2, 0, width, photoSize.height)
        }
        val height = (photoSize.width / aspect).roundToInt().coerceIn(1, photoSize.height)
        return PhotoArea(0, (photoSize.height - height) / 2, photoSize.width, height)
    }
}
