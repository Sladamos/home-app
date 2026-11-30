package com.sladamos.book.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class DescriptionTest {

    @Test
    void shouldAcceptDescriptionOfMaximumLength() {
        String text = "a".repeat(Description.MAX_LENGTH);

        assertThat(new Description(text).value()).isEqualTo(text);
    }

    @Test
    void shouldRejectDescriptionLongerThanMaximum() {
        assertThatThrownBy(() -> new Description("a".repeat(Description.MAX_LENGTH + 1)))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.description");
    }

    @Test
    void shouldRejectMissingDescription() {
        assertThatThrownBy(() -> new Description(null)).isInstanceOf(InvalidValueException.class);
    }
}
