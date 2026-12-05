package com.sladamos.scanner

class IsbnBarcode {

    private val length = 13
    private val bookPrefixes = listOf("978", "979")
    private val oddWeight = 1
    private val evenWeight = 3
    private val base = 10

    fun isbnOf(rawValue: String): String? {
        if (rawValue.length != length || !rawValue.all { character -> character.isDigit() }) {
            return null
        }
        if (bookPrefixes.none { prefix -> rawValue.startsWith(prefix) }) {
            return null
        }
        return rawValue.takeIf { it.last().digitToInt() == checkDigitOf(rawValue) }
    }

    private fun checkDigitOf(rawValue: String): Int {
        val weightedSum = rawValue.dropLast(1)
            .mapIndexed { index, digit -> digit.digitToInt() * if (index % 2 == 0) oddWeight else evenWeight }
            .sum()
        return (base - weightedSum % base) % base
    }
}
