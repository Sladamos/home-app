package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.data.Offset
import org.junit.jupiter.api.Test

class CoverFrameTest {

    private val coverFrame = CoverFrame(0.7f, 0.94f)

    private val precision = Offset.offset(0.01f)

    @Test
    fun fillsAlmostTheWholeHeightOfATallFreeArea() {
        val size = coverFrame.sizeIn(1000f, 1000f)

        assertThat(size.width).isCloseTo(940f * 0.7f, precision)
        assertThat(size.height).isCloseTo(940f, precision)
    }

    @Test
    fun fillsAlmostTheWholeWidthOfAWideFreeArea() {
        val size = coverFrame.sizeIn(400f, 1000f)

        assertThat(size.width).isCloseTo(376f, precision)
        assertThat(size.height).isCloseTo(376f / 0.7f, precision)
    }

    @Test
    fun keepsTheRatioOfABookCover() {
        val size = coverFrame.sizeIn(1080f, 1500f)

        assertThat(size.width / size.height).isCloseTo(0.7f, Offset.offset(0.001f))
    }

    @Test
    fun takesNoSpaceWhenThereIsNoFreeArea() {
        assertThat(coverFrame.sizeIn(0f, 0f)).isEqualTo(FrameSize(0f, 0f))
    }
}
