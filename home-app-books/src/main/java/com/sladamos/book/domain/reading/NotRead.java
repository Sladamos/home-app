package com.sladamos.book.domain.reading;

import java.util.Optional;

public final class NotRead implements ReadingState {

    @Override
    public ReadingStatus status() {
        return ReadingStatus.NOT_READ;
    }

    @Override
    public Optional<ReadDate> finishedOn() {
        return Optional.empty();
    }

    @Override
    public ReadingState start() {
        return new ReadingInProgress();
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
        return other instanceof NotRead;
    }

    @Override
    public int hashCode() {
        return status().hashCode();
    }
}
