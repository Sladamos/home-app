package com.sladamos.scanner

data class ScreenFrame(val screenWidth: Float, val screenHeight: Float, val frame: CoverCorners) {

    fun aspect(): Float {
        return screenWidth / screenHeight
    }

    fun cornersOn(photoSize: PhotoSize): CoverCorners {
        val photoFit = PhotoFit(photoSize, screenWidth, screenHeight)
        return frame.mapped { corner -> photoFit.inPhoto(corner).within(photoSize) }
    }
}
