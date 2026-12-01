package com.sladamos.book.domain.reading;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.stream.Stream;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ReadingStatusTest {

    private final ReadDate readOn = new ReadDate(
            LocalDate.parse("2026-11-20"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

    Stream<Arguments> readings() {
        return Stream.of(
                Arguments.of(ReadingStatus.NOT_READ, new Reading.NotRead()),
                Arguments.of(ReadingStatus.READING, new Reading.InProgress()),
                Arguments.of(ReadingStatus.FINISHED, new Reading.Finished(readOn)),
                Arguments.of(ReadingStatus.FINISHED, new Reading.Finished()));
    }

    @ParameterizedTest
    @MethodSource("readings")
    void shouldRestoreReadingFromItsStoredParts(ReadingStatus status, Reading expected) {
        Reading restored = status.restore(expected.finishedOn().orElse(null));

        assertThat(restored).isEqualTo(expected);
        assertThat(restored.status()).isEqualTo(status);
    }
}
