package com.sladamos.book.domain.details;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PageCountTest {

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 1200})
    void shouldAcceptNonNegativePageCount(int value) {
        assertThat(new PageCount(value).value()).isEqualTo(value);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, Integer.MIN_VALUE})
    void shouldRejectNegativePageCount(int value) {
        assertThatThrownBy(() -> new PageCount(value))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.pages");
    }
}
