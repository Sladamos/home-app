package com.sladamos.book.domain.details;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class IsbnTest {

    @ParameterizedTest
    @ValueSource(strings = {"9780441172719", "9788375780598", "0441172717", "080442957X", "097522980X"})
    void shouldAcceptIsbnWithValidChecksum(String value) {
        assertThat(new Isbn(value).value()).isEqualTo(value);
    }

    @Test
    void shouldStripWhitespaceAndUpperCaseCheckDigit() {
        assertThat(new Isbn(" 080442957x ").value()).isEqualTo("080442957X");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(
            strings = {
                "9780441172710",
                "0441172718",
                "X441172717",
                "978044117271",
                "04411727171",
                "978-0441172719",
                "978044117271X"
            })
    void shouldRejectInvalidIsbn(String value) {
        assertThatThrownBy(() -> new Isbn(value))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.isbn");
    }

    @Test
    void shouldCompareByValueAndPrintIt() {
        Isbn isbn = new Isbn("9780441172719");

        assertThat(isbn).isEqualTo(new Isbn(" 9780441172719")).hasSameHashCodeAs(new Isbn("9780441172719"));
        assertThat(isbn).isNotEqualTo(new Isbn("0441172717")).isNotEqualTo("9780441172719");
        assertThat(isbn).hasToString("9780441172719");
    }
}
