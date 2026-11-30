package com.sladamos.book.domain.details;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class TitleTest {

    @Test
    void shouldStripSurroundingWhitespace() {
        assertThat(new Title("  Dune  ").value()).isEqualTo("Dune");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n"})
    void shouldRejectMissingTitle(String value) {
        assertThatThrownBy(() -> new Title(value))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.title");
    }

    @Test
    void shouldExposeTranslationKey() {
        assertThatThrownBy(() -> new Title(" "))
                .isInstanceOfSatisfying(InvalidValueException.class, exception -> assertThat(exception.messageKey())
                        .isEqualTo("book.validation.title"));
    }
}
