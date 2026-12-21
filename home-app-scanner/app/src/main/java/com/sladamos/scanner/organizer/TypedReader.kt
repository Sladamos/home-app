package com.sladamos.scanner.organizer

interface TypedReader<T : Any> {

    val wholeLength: Int

    fun read(text: String): T?
}
