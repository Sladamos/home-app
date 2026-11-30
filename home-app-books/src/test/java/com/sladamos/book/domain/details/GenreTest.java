package com.sladamos.book.domain.details;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class GenreTest {

    @Test
    void shouldKeepSpellingWithoutSurroundingWhitespace() {
        assertThat(new Genre("  Science Fiction ").value()).isEqualTo("Science Fiction");
    }

    @Test
    void shouldTreatNamesDifferingOnlyInCaseAndSpacesAsEqual() {
        assertThat(new Genre("Science Fiction"))
                .isEqualTo(new Genre(" science   FICTION"))
                .hasSameHashCodeAs(new Genre(" science   FICTION"));
    }

    @Test
    void shouldUseCollapsedLowerCaseAsKey() {
        assertThat(new Genre(" science   FICTION").key()).isEqualTo("science fiction");
    }

    @Test
    void shouldDistinguishDifferentNames() {
        assertThat(new Genre("Science Fiction")).isNotEqualTo(new Genre("Science Fiction Jr"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankName(String value) {
        assertThatThrownBy(() -> new Genre(value))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("genre.validation.name");
    }

    @Test
    void shouldNotEqualOtherTypes() {
        assertThat(new Genre("Science Fiction")).isNotEqualTo("Science Fiction");
    }
}
