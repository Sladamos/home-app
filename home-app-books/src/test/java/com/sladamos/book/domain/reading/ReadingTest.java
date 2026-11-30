package com.sladamos.book.domain.reading;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class ReadingTest {

    private final ReadDate march = new ReadDate(
            LocalDate.parse("2026-03-01"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

    @Test
    void shouldStartReadingUnreadOrFinishedBook() {
        assertThat(new Reading.NotRead().start().status()).isEqualTo(ReadingStatus.READING);
        assertThat(new Reading.Finished(march).start().status()).isEqualTo(ReadingStatus.READING);
    }

    @Test
    void shouldNotStartReadingTwice() {
        assertThatThrownBy(() -> new Reading.InProgress().start())
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.reading.start.alreadyReading");
    }

    @Test
    void shouldFinishFromAnyStateKeepingDate() {
        assertThat(new Reading.NotRead().finish(march).finishedOn()).contains(march);
        assertThat(new Reading.InProgress().finish(march).finishedOn()).contains(march);
    }

    @Test
    void shouldResetToNotRead() {
        Reading reset = new Reading.Finished(march).reset();

        assertThat(reset.status()).isEqualTo(ReadingStatus.NOT_READ);
        assertThat(reset.finishedOn()).isEmpty();
    }

    @Test
    void shouldRequireDateForFinishedReading() {
        assertThatThrownBy(() -> new Reading.Finished(null)).isInstanceOf(InvalidValueException.class);
    }
}
