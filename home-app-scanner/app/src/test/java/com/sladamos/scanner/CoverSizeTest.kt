package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class CoverSizeTest {

    private val coverSize = CoverSize()

    @Test
    fun shrinksABigPhotoToTwelveHundredPixelsOnTheLongerSide() {
        assertThat(coverSize.scaled(3000, 4000)).isEqualTo(PhotoSize(900, 1200))
    }

    @Test
    fun keepsASmallPhotoAsItIs() {
        assertThat(coverSize.scaled(800, 1100)).isEqualTo(PhotoSize(800, 1100))
    }
}
