package com.sladamos.book.domain.details;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PublisherTest {

    @Test
    void shouldStripSurroundingWhitespace() {
        assertThat(new Publisher(" Rebis ").name()).isEqualTo("Rebis");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankName(String name) {
        assertThatThrownBy(() -> new Publisher(name))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.publisher");
    }
}
