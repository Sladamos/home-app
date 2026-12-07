package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.data.Offset
import org.junit.jupiter.api.Test

class CoverStraighteningTest {

    private val red = 0xFFFF0000.toInt()
    private val blue = 0xFF0000FF.toInt()
    private val interpolationReach = 1.5f
    private val tilted = CoverCorners(
        CornerPoint(60f, 20f),
        CornerPoint(150f, 45f),
        CornerPoint(185f, 190f),
        CornerPoint(15f, 170f),
    )
    private val steep = CoverCorners(
        CornerPoint(90f, 10f),
        CornerPoint(110f, 10f),
        CornerPoint(195f, 190f),
        CornerPoint(5f, 190f),
    )

    private fun assertNear(actual: CornerPoint, expected: CornerPoint) {
        assertThat(actual.x).isCloseTo(expected.x, Offset.offset(0.01f))
        assertThat(actual.y).isCloseTo(expected.y, Offset.offset(0.01f))
    }

    private fun photoWithCoverInside(corners: CoverCorners): PixelGrid {
        val width = 200
        val height = 200
        val pixels = IntArray(width * height) { index ->
            val point = CornerPoint(index % width + 0.5f, index / width + 0.5f)
            if (inside(corners, point, interpolationReach)) red else blue
        }
        return PixelGrid(width, height, pixels)
    }

    private fun inside(corners: CoverCorners, point: CornerPoint, reach: Float = 0f): Boolean {
        val points = corners.points()
        return points.indices.all { index ->
            val from = points[index]
            val to = points[(index + 1) % points.size]
            val side = (to.x - from.x) * (point.y - from.y) - (to.y - from.y) * (point.x - from.x)
            side / from.distanceTo(to) >= -reach
        }
    }

    private fun blueShare(pixel: Int): Float {
        val blueness = pixel and 0xFF
        val redness = (pixel shr 16) and 0xFF
        return blueness / (blueness + redness).coerceAtLeast(1).toFloat()
    }

    @Test
    fun putsTheCornersOfTheCoverOnTheMarkedCorners() {
        val straightening = CoverStraightening(tilted, PhotoSize(100, 150))

        assertNear(straightening.photoPointOf(0f, 0f), tilted.topLeft)
        assertNear(straightening.photoPointOf(100f, 0f), tilted.topRight)
        assertNear(straightening.photoPointOf(100f, 150f), tilted.bottomRight)
        assertNear(straightening.photoPointOf(0f, 150f), tilted.bottomLeft)
    }

    @Test
    fun scalesAnUprightRectangleEvenly() {
        val upright = CoverCorners(CornerPoint(10f, 20f), CornerPoint(110f, 20f), CornerPoint(110f, 220f), CornerPoint(10f, 220f))
        val straightening = CoverStraightening(upright, PhotoSize(50, 100))

        assertNear(straightening.photoPointOf(25f, 50f), CornerPoint(60f, 120f))
    }

    @Test
    fun takesEveryPixelOfTheCoverFromInsideTheMarkedCornersEvenInSteepPerspective() {
        val cover = PhotoSize(40, 60)
        val straightening = CoverStraightening(steep, cover)

        val outside = (0 until cover.width * cover.height).map { index ->
            straightening.photoPointOf(index % cover.width + 0.5f, index / cover.width + 0.5f)
        }.filterNot { point -> inside(steep, point) }

        assertThat(outside).isEmpty()
    }

    @Test
    fun leavesEverythingOutsideTheMarkedCornersOutOfTheCover() {
        listOf(tilted, steep).forEach { corners ->
            val cover = CoverStraightening(corners, PhotoSize(40, 60)).straightened(photoWithCoverInside(corners))

            assertThat(cover.width).isEqualTo(40)
            assertThat(cover.height).isEqualTo(60)
            assertThat(cover.pixels.filter { pixel -> blueShare(pixel) > 0.5f }).isEmpty()
        }
    }

    @Test
    fun keepsTheCoverOpaque() {
        val cover = CoverStraightening(tilted, PhotoSize(40, 60)).straightened(photoWithCoverInside(tilted))

        assertThat(cover.pixels.map { pixel -> pixel ushr 24 }.distinct()).containsExactly(0xFF)
    }

    @Test
    fun staysOnThePhotoWhenACornerSitsOnItsVeryEdge() {
        val toTheEdges = CoverCorners(CornerPoint(0f, 0f), CornerPoint(200f, 0f), CornerPoint(200f, 200f), CornerPoint(0f, 200f))

        val cover = CoverStraightening(toTheEdges, PhotoSize(20, 20)).straightened(photoWithCoverInside(toTheEdges))

        assertThat(cover.pixels.distinct()).containsExactly(red)
    }
}
