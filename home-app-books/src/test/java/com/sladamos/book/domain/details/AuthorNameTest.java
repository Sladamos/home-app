package com.sladamos.book.domain.details;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class AuthorNameTest {

    @Test
    void shouldKeepSpellingWithoutSurroundingWhitespace() {
        assertThat(new AuthorName("  J.K. Rowling ").value()).isEqualTo("J.K. Rowling");
    }

    @Test
    void shouldTreatNamesDifferingOnlyInCaseAndSpacesAsEqual() {
        assertThat(new AuthorName("J.K. Rowling"))
                .isEqualTo(new AuthorName("  j.k.   ROWLING "))
                .hasSameHashCodeAs(new AuthorName("  j.k.   ROWLING "));
    }

    @Test
    void shouldUseCollapsedLowerCaseAsKey() {
        assertThat(new AuthorName("  j.k.   ROWLING ").key()).isEqualTo("j.k. rowling");
    }

    @Test
    void shouldDistinguishDifferentNames() {
        assertThat(new AuthorName("J.K. Rowling")).isNotEqualTo(new AuthorName("J.K. Rowling Jr"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankName(String value) {
        assertThatThrownBy(() -> new AuthorName(value))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("author.validation.name");
    }

    @Test
    void shouldNotEqualOtherTypes() {
        assertThat(new AuthorName("J.K. Rowling")).isNotEqualTo("J.K. Rowling");
    }
}
