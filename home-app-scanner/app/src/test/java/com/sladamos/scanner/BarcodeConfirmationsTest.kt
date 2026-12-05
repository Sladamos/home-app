package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class BarcodeConfirmationsTest {

    private val potop = "9788308060179"
    private val misread = "9787608060179"
    private var nowMillis = 1_000_000L
    private val barcodeConfirmations = BarcodeConfirmations { nowMillis }

    private fun readAfter(millis: Long, isbn: String): Boolean {
        nowMillis += millis
        return barcodeConfirmations.isConfirmed(isbn)
    }

    @Test
    fun acceptsANumberReadThreeTimesInAMoment() {
        assertThat(readAfter(0L, potop)).isFalse()
        assertThat(readAfter(100L, potop)).isFalse()
        assertThat(readAfter(100L, potop)).isTrue()
    }

    @Test
    fun ignoresAMisreadSeenInASingleFrame() {
        readAfter(0L, potop)
        assertThat(readAfter(100L, misread)).isFalse()
        readAfter(100L, potop)
        assertThat(readAfter(100L, potop)).isTrue()
        assertThat(readAfter(2_000L, misread)).isFalse()
    }

    @Test
    fun forgetsReadsOlderThanTheMoment() {
        readAfter(0L, potop)
        readAfter(100L, potop)

        assertThat(readAfter(2_000L, potop)).isFalse()
    }
}
