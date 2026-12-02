package com.sladamos.book.domain.details;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class LanguageTest {

    @Test
    void shouldKeepIsoCodeInLowerCase() {
        assertThat(new Language(" PL ").code()).isEqualTo("pl");
        assertThat(new Language("la").code()).isEqualTo("la");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"polski", "xx", "pol", "p"})
    void shouldRejectAnythingButIsoLanguageCode(String code) {
        assertThatThrownBy(() -> new Language(code))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.language");
    }
}
