package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class CoverCornersTest {

    private val photoSize = PhotoSize(1000, 2000)
    private val corners = CoverCorners(photoSize)

    @Test
    fun startsAsARectangleInsideThePhoto() {
        assertThat(corners.points()).containsExactly(
            CornerPoint(100f, 200f),
            CornerPoint(900f, 200f),
            CornerPoint(900f, 1800f),
            CornerPoint(100f, 1800f),
        )
    }

    @Test
    fun findsTheCornerUnderTheFingerOnlyWhenItIsCloseEnough() {
        assertThat(corners.nearest(CornerPoint(880f, 1790f), 50f)).isEqualTo(2)
        assertThat(corners.nearest(CornerPoint(500f, 1000f), 50f)).isNull()
    }

    @Test
    fun movesOneCornerAndKeepsItOnThePhoto() {
        val moved = corners.moved(0, CornerPoint(-40f, 300f), photoSize)

        assertThat(moved.topLeft).isEqualTo(CornerPoint(0f, 300f))
        assertThat(moved.topRight).isEqualTo(corners.topRight)
    }

    @Test
    fun straightensToTheLongerOfTheOppositeEdges() {
        val leaning = CoverCorners(
            CornerPoint(0f, 0f),
            CornerPoint(600f, 0f),
            CornerPoint(500f, 800f),
            CornerPoint(100f, 800f),
        )

        assertThat(leaning.straightSize()).isEqualTo(PhotoSize(600, 806))
    }
}
