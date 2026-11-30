package com.sladamos.book.domain.copy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PersonTest {

    @Test
    void shouldStripSurroundingWhitespace() {
        assertThat(new Person("  Jan Kowalski ").name()).isEqualTo("Jan Kowalski");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankName(String name) {
        assertThatThrownBy(() -> new Person(name))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.person");
    }
}
