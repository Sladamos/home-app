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

    @Test
    fun readsABigPhotoInFewerPixelsButNotFewerThanNeeded() {
        assertThat(coverSize.sampleOf(3000, 4000)).isEqualTo(2)
        assertThat(coverSize.sampleOf(6000, 8000)).isEqualTo(4)
        assertThat(coverSize.sampleOf(800, 1100)).isEqualTo(1)
    }
}
