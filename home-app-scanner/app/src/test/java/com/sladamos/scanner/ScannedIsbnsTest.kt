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
        assertThat(scannedIsbns.reachedComputer(isbn)).isFalse()
    }

    @Test
    fun remembersABookThatReachedTheComputer() {
        val sent = ScannedIsbns(emptyList()).sending(isbn).answered(isbn, ScanStatus.SENT)
        val inLibrary = ScannedIsbns(emptyList()).sending(isbn).answered(isbn, ScanStatus.IN_LIBRARY)

        assertThat(sent.reachedComputer(isbn)).isTrue()
        assertThat(inLibrary.reachedComputer(isbn)).isTrue()
        assertThat(sent.isSending(isbn)).isFalse()
    }

    @Test
    fun letsABookThatFailedBeSentAgain() {
        val scannedIsbns = ScannedIsbns(emptyList()).sending(isbn).answered(isbn, ScanStatus.FAILED)

        assertThat(scannedIsbns.isSending(isbn)).isFalse()
        assertThat(scannedIsbns.reachedComputer(isbn)).isFalse()
        assertThat(scannedIsbns.sending(isbn).entries).containsExactly(ScannedIsbn(isbn, ScanStatus.SENDING))
    }

    @Test
    fun doesNotKnowABookThatWasNeverScanned() {
        assertThat(ScannedIsbns(emptyList()).isSending(isbn)).isFalse()
        assertThat(ScannedIsbns(emptyList()).reachedComputer(isbn)).isFalse()
    }

    @Test
    fun keepsTheStateOfTheCoverOfEachBook() {
        val other = "9788308060179"
        val scannedIsbns = ScannedIsbns(emptyList())
            .sending(isbn)
            .sending(other)
            .answered(isbn, ScanStatus.SENT)
            .withCover(isbn, CoverStatus.SENDING)

        assertThat(scannedIsbns.entries).containsExactly(
            ScannedIsbn(other, ScanStatus.SENDING),
            ScannedIsbn(isbn, ScanStatus.SENT, CoverStatus.SENDING),
        )
    }

    @Test
    fun offersTheCoverOnlyForTheNewestAnsweredBookWithoutOne() {
        val other = "9788308060179"
        val newestSent = ScannedIsbns(emptyList()).sending(other).sending(isbn).answered(isbn, ScanStatus.SENT)
        val stillSending = ScannedIsbns(emptyList()).sending(isbn)
        val withCover = newestSent.withCover(isbn, CoverStatus.SENT)

        assertThat(newestSent.newestWithoutCover()).isEqualTo(ScannedIsbn(isbn, ScanStatus.SENT))
        assertThat(stillSending.newestWithoutCover()).isNull()
        assertThat(withCover.newestWithoutCover()).isNull()
    }
}
