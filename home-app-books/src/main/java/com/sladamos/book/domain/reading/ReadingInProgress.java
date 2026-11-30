package com.sladamos.book.domain.reading;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import java.util.Optional;

public final class ReadingInProgress implements ReadingState {

    @Override
    public ReadingStatus status() {
        return ReadingStatus.READING;
    }

    @Override
    public Optional<ReadDate> finishedOn() {
        return Optional.empty();
    }

    @Override
    public ReadingState start() {
        throw new BookRuleViolationException("book.reading.start.alreadyReading");
    }

    @Override
    public ReadingState finish(ReadDate date) {
        return new ReadingFinished(date);
    }

    @Override
    public ReadingState reset() {
        return new NotRead();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ReadingInProgress;
    }

    @Override
    public int hashCode() {
        return status().hashCode();
    }
}
