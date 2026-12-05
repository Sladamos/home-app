package com.sladamos.scanner

class BarcodeSightings(private val currentMillis: () -> Long) {

    private val sameSightingMillis = 3_000L
    private val lastSeenMillis = HashMap<String, Long>()

    fun isStillInView(isbn: String): Boolean {
        val nowMillis = currentMillis()
        val previousMillis = lastSeenMillis.put(isbn, nowMillis) ?: return false
        return nowMillis - previousMillis < sameSightingMillis
    }

    fun forget() {
        lastSeenMillis.clear()
    }
}
