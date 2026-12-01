package com.sladamos.book.domain.details;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CoverColorTest {

    @Test
    void shouldKeepHexColorInLowerCaseWithoutSurroundingSpaces() {
        assertThat(new CoverColor(" #1F5F4A ").value()).isEqualTo("#1f5f4a");
    }

    @Test
    void shouldUsePurpleAsDefault() {
        assertThat(CoverColor.DEFAULT.value()).isEqualTo("#6d28d9");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"6d28d9", "#6d28d", "#6d28d9f", "#gggggg", "red", "#6d 28d9"})
    void shouldRejectAnythingButSixDigitHexColor(String value) {
        assertThatThrownBy(() -> new CoverColor(value))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.coverColor");
    }
}
