package com.sladamos.scanner.organizer

data class TypedText<T : Any>(
    private val typedReader: TypedReader<T>,
    val text: String = "",
    private val refused: Boolean = false,
) {

    val value: T? = typedReader.read(text)
    val empty = text.isBlank()
    val wrong = !empty && value == null && (refused || text.count { sign -> sign.isDigit() } >= typedReader.wholeLength)

    fun type(text: String) = TypedText(typedReader, text)

    fun refuse() = copy(refused = true)
}
