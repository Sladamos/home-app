package com.sladamos.book.domain.details;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import org.junit.jupiter.api.Test;

class DescriptionTest {

    @Test
    void shouldAcceptDescriptionOfMaximumLength() {
        String text = "a".repeat(300);

        assertThat(new Description(text).value()).isEqualTo(text);
    }

    @Test
    void shouldRejectDescriptionLongerThanMaximum() {
        assertThatThrownBy(() -> new Description("a".repeat(301)))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.description");
    }

    @Test
    void shouldRejectMissingDescription() {
        assertThatThrownBy(() -> new Description(null)).isInstanceOf(InvalidValueException.class);
    }
}
