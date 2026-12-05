package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ScannedIsbnsTest {

    private val isbn = "9788328708051"

    @Test
    fun putsTheNewestScanFirst() {
        val scannedIsbns = ScannedIsbns(emptyList()).sending("9791032305690").sending(isbn)

        assertThat(scannedIsbns.entries.map { entry -> entry.isbn }).containsExactly(isbn, "9791032305690")
    }

    @Test
    fun knowsABookIsStillBeingSent() {
        val scannedIsbns = ScannedIsbns(emptyList()).sending(isbn)

        assertThat(scannedIsbns.isSending(isbn)).isTrue()
    }

    @Test
    fun letsAnAnsweredBookBeSentAgain() {
        val scannedIsbns = ScannedIsbns(emptyList()).sending(isbn).answered(isbn, ScanStatus.SENT)

        assertThat(scannedIsbns.isSending(isbn)).isFalse()
        assertThat(scannedIsbns.sending(isbn).entries).containsExactly(ScannedIsbn(isbn, ScanStatus.SENDING))
    }
}
