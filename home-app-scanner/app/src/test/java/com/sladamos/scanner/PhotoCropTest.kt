package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class PhotoCropTest {

    private val photoCrop = PhotoCrop()

    @Test
    fun cutsTheSidesOfAPhotoWiderThanTheScreen() {
        assertThat(photoCrop.centered(PhotoSize(1920, 2560), 0.5f)).isEqualTo(PhotoArea(320, 0, 1280, 2560))
    }

    @Test
    fun cutsTheTopAndBottomOfAPhotoTallerThanTheScreen() {
        assertThat(photoCrop.centered(PhotoSize(1000, 3000), 0.5f)).isEqualTo(PhotoArea(0, 500, 1000, 2000))
    }
}
