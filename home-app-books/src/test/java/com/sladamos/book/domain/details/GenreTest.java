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

    @ParameterizedTest
    @ValueSource(strings = {"Sci-Fi", "scifi", "SCI FI", "Sci.Fi", "sci_fi", "Sci–Fi", " s c i - f i ", "Śći-Fi"})
    void shouldTreatNamesDifferingInCaseSpacesHyphensAndDotsAsEqual(String spelling) {
        assertThat(new Genre(spelling)).isEqualTo(new Genre("Sci-Fi")).hasSameHashCodeAs(new Genre("Sci-Fi"));
    }

    @Test
    void shouldTreatPolishLettersAsTheirPlainCounterparts() {
        assertThat(new Genre("Młodziezowa")).isEqualTo(new Genre("Młodzieżowa"));
        assertThat(new Genre("Łódź").key()).isEqualTo("lodz");
    }

    @Test
    void shouldUseLowerCaseWithoutSpacesHyphensAndDotsAsKey() {
        assertThat(new Genre(" Science-FICTION. ").key()).isEqualTo("sciencefiction");
    }

    @Test
    void shouldDistinguishDifferentNames() {
        assertThat(new Genre("Science Fiction")).isNotEqualTo(new Genre("Science Fiction Jr"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "-", " . _ "})
    void shouldRejectBlankName(String value) {
        assertThatThrownBy(() -> new Genre(value))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.genre");
    }

    @Test
    void shouldRejectANameWithACommaThatSeparatesGenres() {
        assertThatThrownBy(() -> new Genre("Kryminał, Thriller"))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.genreComma");
    }

    @Test
    void shouldNotEqualOtherTypes() {
        assertThat(new Genre("Science Fiction")).isNotEqualTo("Science Fiction");
    }
}
