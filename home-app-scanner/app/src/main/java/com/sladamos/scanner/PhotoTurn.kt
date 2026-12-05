package com.sladamos.scanner

import android.graphics.Bitmap
import android.graphics.Matrix

class PhotoTurn {

    fun upright(photo: Bitmap, rotationDegrees: Int): Bitmap {
        if (rotationDegrees == 0) {
            return photo
        }
        val rotation = Matrix()
        rotation.postRotate(rotationDegrees.toFloat())
        return Bitmap.createBitmap(photo, 0, 0, photo.width, photo.height, rotation, true)
    }
}
