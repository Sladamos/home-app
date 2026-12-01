package com.sladamos.book.domain.reading;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class ReadingStateTest {

    private final ReadDate march = new ReadDate(
            LocalDate.parse("2026-03-01"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

    @Test
    void shouldStartReadingUnreadOrFinishedBook() {
        assertThat(new NotRead().start().status()).isEqualTo(ReadingStatus.READING);
        assertThat(new ReadingFinished(march).start().status()).isEqualTo(ReadingStatus.READING);
    }

    @Test
    void shouldNotStartReadingTwice() {
        assertThatThrownBy(() -> new ReadingInProgress().start())
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.reading.start.alreadyReading");
    }

    @Test
    void shouldFinishFromAnyStateKeepingDate() {
        assertThat(new NotRead().finish(march).finishedOn()).contains(march);
        assertThat(new ReadingInProgress().finish(march).finishedOn()).contains(march);
    }

    @Test
    void shouldResetToNotRead() {
        ReadingState reset = new ReadingFinished(march).reset();

        assertThat(reset.status()).isEqualTo(ReadingStatus.NOT_READ);
        assertThat(reset.finishedOn()).isEmpty();
    }

    @Test
    void shouldAllowFinishedReadingWithoutDate() {
        assertThat(new ReadingFinished().finishedOn()).isEmpty();
        assertThat(new ReadingFinished().status()).isEqualTo(ReadingStatus.FINISHED);
    }

    @Test
    void shouldCompareReadingByStatusAndDate() {
        assertThat(new ReadingFinished(march))
                .isEqualTo(new ReadingFinished(march))
                .hasSameHashCodeAs(new ReadingFinished(march))
                .isNotEqualTo(new ReadingFinished())
                .isNotEqualTo(new ReadingInProgress())
                .isNotEqualTo("FINISHED");
        assertThat(new NotRead()).isEqualTo(new NotRead());
    }

    @Test
    void shouldFinishOrResetBookThatWasNotRead() {
        ReadingState notRead = new NotRead();

        assertThat(notRead.finish(march)).isEqualTo(new ReadingFinished(march));
        assertThat(notRead.reset()).isEqualTo(new NotRead());
    }
}
