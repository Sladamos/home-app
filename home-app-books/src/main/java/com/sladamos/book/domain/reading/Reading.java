package com.sladamos.book.domain.reading;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import java.util.Objects;
import java.util.Optional;

public abstract sealed class Reading permits Reading.NotRead, Reading.InProgress, Reading.Finished {

    public abstract ReadingStatus status();

    public Optional<ReadDate> finishedOn() {
        return Optional.empty();
    }

    public Reading start() {
        return new InProgress();
    }

    public Reading finish(ReadDate date) {
        return new Finished(date);
    }

    public Reading reset() {
        return new NotRead();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Reading that
                && status() == that.status()
                && finishedOn().equals(that.finishedOn());
    }

    @Override
    public int hashCode() {
        return Objects.hash(status(), finishedOn());
    }

    @Override
    public String toString() {
        return status() + finishedOn().map(date -> " on " + date).orElse("");
    }

    public static final class NotRead extends Reading {

        @Override
        public ReadingStatus status() {
            return ReadingStatus.NOT_READ;
        }
    }

    public static final class InProgress extends Reading {

        @Override
        public ReadingStatus status() {
            return ReadingStatus.READING;
        }

        @Override
        public Reading start() {
            throw new BookRuleViolationException("book.reading.start.alreadyReading");
        }
    }

    public static final class Finished extends Reading {

        private final ReadDate date;

        public Finished() {
            this(null);
        }

        public Finished(ReadDate date) {
            this.date = date;
        }

        @Override
        public ReadingStatus status() {
            return ReadingStatus.FINISHED;
        }

        @Override
        public Optional<ReadDate> finishedOn() {
            return Optional.ofNullable(date);
        }
    }
}
