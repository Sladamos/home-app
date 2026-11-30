package com.sladamos.book.domain.details;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RatingTest {

    @ParameterizedTest
    @ValueSource(ints = {1, 3, 5})
    void shouldAcceptRatingFromOneToFive(int value) {
        assertThat(new Rating(value).value()).isEqualTo(value);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 6, -1})
    void shouldRejectRatingOutsideScale(int value) {
        assertThatThrownBy(() -> new Rating(value))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.rating");
    }
}
