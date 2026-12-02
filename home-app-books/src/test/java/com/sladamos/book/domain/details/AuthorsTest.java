package com.sladamos.book.domain.details;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class AuthorsTest {

    private final Set<AuthorName> prus = Set.of(new AuthorName("Bolesław Prus"));

    @Test
    void shouldNameAuthors() {
        Authors authors = new Authors(prus);

        assertThat(authors.authorship()).isEqualTo(Authorship.NAMED);
        assertThat(authors.names()).isEqualTo(prus);
    }

    @Test
    void shouldRequireNamesForNamedAuthors() {
        assertThatThrownBy(() -> new Authors(Set.of()))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.authors.required");
    }

    @ParameterizedTest
    @EnumSource(
            value = Authorship.class,
            names = {"UNKNOWN", "COLLECTIVE"})
    void shouldKeepUnnamedAuthorsWithoutNames(Authorship authorship) {
        assertThat(new Authors(authorship).names()).isEmpty();
        assertThatThrownBy(() -> new Authors(authorship, prus))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.authors.unnamedWithNames");
    }

    @Test
    void shouldRequireAuthorship() {
        assertThatThrownBy(() -> new Authors(null, prus))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.authorship");
    }
}
