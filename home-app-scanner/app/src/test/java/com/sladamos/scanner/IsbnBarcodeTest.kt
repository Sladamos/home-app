package com.sladamos.scanner

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class IsbnBarcodeTest {

    private val isbnBarcode = IsbnBarcode()

    @Test
    fun acceptsABookBarcode() {
        assertThat(isbnBarcode.isbnOf("9788328708051")).isEqualTo("9788328708051")
    }

    @Test
    fun acceptsABookBarcodeStartingWith979() {
        assertThat(isbnBarcode.isbnOf("9791032305690")).isEqualTo("9791032305690")
    }

    @Test
    fun refusesAWrongCheckDigit() {
        assertThat(isbnBarcode.isbnOf("9788328708052")).isNull()
    }

    @Test
    fun refusesAGroceryBarcode() {
        assertThat(isbnBarcode.isbnOf("5901234123457")).isNull()
    }

    @Test
    fun refusesTextThatIsNotThirteenDigits() {
        assertThat(isbnBarcode.isbnOf("97883287080")).isNull()
        assertThat(isbnBarcode.isbnOf("978832870805X")).isNull()
    }
}
