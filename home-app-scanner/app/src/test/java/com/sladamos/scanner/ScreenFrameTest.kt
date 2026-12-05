package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ScreenFrameTest {

    @Test
    fun putsTheCornersWhereTheFrameWasOnTheScreen() {
        val frame = CoverCorners(
            CornerPoint(100f, 200f),
            CornerPoint(400f, 200f),
            CornerPoint(400f, 600f),
            CornerPoint(100f, 600f),
        )
        val screenFrame = ScreenFrame(500f, 1000f, frame)

        val corners = screenFrame.cornersOn(PhotoSize(1000, 2000))

        assertThat(screenFrame.aspect()).isEqualTo(0.5f)
        assertThat(corners.points()).containsExactly(
            CornerPoint(200f, 400f),
            CornerPoint(800f, 400f),
            CornerPoint(800f, 1200f),
            CornerPoint(200f, 1200f),
        )
    }
}
