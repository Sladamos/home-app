package com.sladamos.scanner

class BarcodeConfirmations(private val currentMillis: () -> Long) {

    private val windowMillis = 1_500L
    private val readsNeeded = 3
    private val readMillis = HashMap<String, ArrayDeque<Long>>()

    fun isConfirmed(isbn: String): Boolean {
        val nowMillis = currentMillis()
        readMillis.values.forEach { reads -> reads.removeAll { millis -> nowMillis - millis > windowMillis } }
        readMillis.values.removeAll { reads -> reads.isEmpty() }
        val reads = readMillis.getOrPut(isbn) { ArrayDeque() }
        reads.addLast(nowMillis)
        return reads.size >= readsNeeded
    }
}
