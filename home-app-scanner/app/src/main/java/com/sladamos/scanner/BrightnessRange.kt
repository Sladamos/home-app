package com.sladamos.scanner

import kotlin.math.roundToInt

class BrightnessRange(private val darkest: Int, private val brightest: Int) {

    fun adjustable(): Boolean = brightest > darkest

    fun levelAfterDrag(startLevel: Int, draggedPartOfScreen: Float): Int {
        val change = draggedPartOfScreen * (brightest - darkest)
        return (startLevel + change).roundToInt().coerceIn(darkest, brightest)
    }

    fun placeOf(level: Int): Float =
        if (adjustable()) (level - darkest).toFloat() / (brightest - darkest) else 0.5f
}
