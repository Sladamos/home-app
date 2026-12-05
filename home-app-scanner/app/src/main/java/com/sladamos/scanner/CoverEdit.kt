package com.sladamos.scanner

import android.graphics.Bitmap

data class CoverEdit(val isbn: String?, val photo: Bitmap, val corners: CoverCorners) {

    fun photoSize(): PhotoSize {
        return PhotoSize(photo.width, photo.height)
    }
}
