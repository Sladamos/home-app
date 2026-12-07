package com.sladamos.scanner

class PixelGrid(val width: Int, val height: Int, val pixels: IntArray) {

    fun at(x: Int, y: Int): Int {
        return pixels[y * width + x]
    }
}
