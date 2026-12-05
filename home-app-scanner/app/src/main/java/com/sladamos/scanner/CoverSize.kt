package com.sladamos.scanner

class CoverSize {

    private val longestSide = 1200

    fun scaled(width: Int, height: Int): PhotoSize {
        val longer = maxOf(width, height)
        if (longer <= longestSide) {
            return PhotoSize(width, height)
        }
        val scale = longestSide.toDouble() / longer
        return PhotoSize(maxOf(1, Math.round(width * scale).toInt()), maxOf(1, Math.round(height * scale).toInt()))
    }
}
