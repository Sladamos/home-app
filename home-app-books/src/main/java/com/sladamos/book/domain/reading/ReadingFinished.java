package com.sladamos.book.domain.reading;

import java.util.Objects;
import java.util.Optional;

public final class ReadingFinished implements ReadingState {

    private final ReadDate finishedOn;

    public ReadingFinished() {
        this.finishedOn = null;
    }

    public ReadingFinished(ReadDate finishedOn) {
        this.finishedOn = finishedOn;
    }

    @Override
    public ReadingStatus status() {
        return ReadingStatus.FINISHED;
    }

    @Override
    public Optional<ReadDate> finishedOn() {
        return Optional.ofNullable(finishedOn);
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
        return other instanceof ReadingFinished that && Objects.equals(finishedOn, that.finishedOn);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(finishedOn);
    }
}
