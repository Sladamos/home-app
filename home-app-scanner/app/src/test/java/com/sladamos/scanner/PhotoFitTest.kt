package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class PhotoFitTest {

    @Test
    fun fitsATallPhotoInTheMiddleOfAWideBox() {
        val photoFit = PhotoFit(PhotoSize(1000, 2000), 800f, 1000f)

        assertThat(photoFit.scale).isEqualTo(0.5f)
        assertThat(photoFit.left).isEqualTo(150f)
        assertThat(photoFit.top).isEqualTo(0f)
    }

    @Test
    fun turnsAPointOnTheScreenIntoAPointOnThePhotoAndBack() {
        val photoFit = PhotoFit(PhotoSize(1000, 2000), 800f, 1000f)
        val onPhoto = CornerPoint(400f, 600f)

        val onScreen = photoFit.onScreen(onPhoto)

        assertThat(onScreen).isEqualTo(CornerPoint(350f, 300f))
        assertThat(photoFit.inPhoto(onScreen)).isEqualTo(onPhoto)
    }
}
