package com.sladamos.scanner

class CoverFrame(private val ratio: Float, private val share: Float) {

    fun sizeIn(freeWidth: Float, freeHeight: Float): FrameSize {
        val widestByWidth = freeWidth * share
        val widestByHeight = freeHeight * share * ratio
        val width = minOf(widestByWidth, widestByHeight)
        return FrameSize(width, width / ratio)
    }
}
