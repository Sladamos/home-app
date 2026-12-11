package com.sladamos.scanner

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BrightnessRangeTest {

    private val brightnessRange = BrightnessRange(-20, 20)

    @Test
    fun brightensWhenDraggedToTheRight() {
        assertEquals(10, brightnessRange.levelAfterDrag(0, 0.25f))
    }

    @Test
    fun darkensWhenDraggedToTheLeft() {
        assertEquals(-5, brightnessRange.levelAfterDrag(5, -0.25f))
    }

    @Test
    fun staysWithinWhatTheCameraCanDo() {
        assertEquals(20, brightnessRange.levelAfterDrag(15, 0.9f))
        assertEquals(-20, brightnessRange.levelAfterDrag(-15, -0.9f))
    }

    @Test
    fun placesTheLevelOnTheScale() {
        assertEquals(0f, brightnessRange.placeOf(-20), 0.001f)
        assertEquals(0.5f, brightnessRange.placeOf(0), 0.001f)
        assertEquals(1f, brightnessRange.placeOf(20), 0.001f)
    }

    @Test
    fun cannotBeChangedOnACameraWithoutBrightness() {
        val fixedBrightness = BrightnessRange(0, 0)

        assertFalse(fixedBrightness.adjustable())
        assertEquals(0, fixedBrightness.levelAfterDrag(0, 0.5f))
        assertEquals(0.5f, fixedBrightness.placeOf(0), 0.001f)
        assertTrue(brightnessRange.adjustable())
    }
}
