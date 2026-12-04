package com.sladamos.book.domain.details;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CoverColorTest {

    @Test
    void shouldKeepHexColorInLowerCase() {
        assertThat(new CoverColor(" #1D2F6B ").value()).isEqualTo("#1d2f6b");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "zielony", "#12345", "#1234567", "1d2f6b"})
    void shouldRejectWhatIsNotHexColor(String value) {
        assertThatThrownBy(() -> new CoverColor(value))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.coverColor");
    }

    @ParameterizedTest
    @CsvSource({
        "#2f73c9, BLUE",
        "#3a6fd8, BLUE",
        "#e0dccf, WHITE",
        "#0d0d0d, BLACK",
        "#7e2a5a, FUCHSIA",
        "#c8102e, RED",
        "#a3d96b, LIGHT_GREEN",
        "#c4b5fd, MULTICOLOR"
    })
    void shouldFindNearestPaletteShade(String hex, PaletteColor shade) {
        assertThat(new CoverColor(hex).shade()).isEqualTo(shade);
    }
}
