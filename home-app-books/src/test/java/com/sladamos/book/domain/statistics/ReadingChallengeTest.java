package com.sladamos.book.domain.statistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.time.Year;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ReadingChallengeTest {

    @Test
    void shouldKeepOptionalPageGoal() {
        assertThat(new ReadingChallenge(Year.of(2026), 52, null).pageGoal()).isEmpty();
        assertThat(new ReadingChallenge(Year.of(2026), 52, 15000).pageGoal()).contains(15000);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 1001})
    void shouldRejectBookGoalOutsideRange(int books) {
        assertThatThrownBy(() -> new ReadingChallenge(Year.of(2026), books, null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.challenge");
    }

    @Test
    void shouldRejectPageGoalBelowOne() {
        assertThatThrownBy(() -> new ReadingChallenge(Year.of(2026), 10, 0))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.challenge");
    }
}
