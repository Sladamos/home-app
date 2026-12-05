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
    fun doesNotSendTheSameBookTwice() {
        val scannedIsbns = ScannedIsbns(emptyList()).sending(isbn).answered(isbn, ScanStatus.SENT)

        assertThat(scannedIsbns.isNew(isbn)).isFalse()
    }

    @Test
    fun letsAFailedBookBeScannedAgain() {
        val scannedIsbns = ScannedIsbns(emptyList()).sending(isbn).answered(isbn, ScanStatus.FAILED)

        assertThat(scannedIsbns.isNew(isbn)).isTrue()
        assertThat(scannedIsbns.sending(isbn).entries).containsExactly(ScannedIsbn(isbn, ScanStatus.SENDING))
    }
}
