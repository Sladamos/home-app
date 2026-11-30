package com.sladamos.book.domain.reading;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Optional;

public sealed interface Reading permits Reading.NotRead, Reading.InProgress, Reading.Finished {

    ReadingStatus status();

    default Optional<ReadDate> finishedOn() {
        return Optional.empty();
    }

    default Reading start() {
        return new InProgress();
    }

    default Reading finish(ReadDate date) {
        return new Finished(date);
    }

    default Reading reset() {
        return new NotRead();
    }

    record NotRead() implements Reading {

        @Override
        public ReadingStatus status() {
            return ReadingStatus.NOT_READ;
        }
    }

    record InProgress() implements Reading {

        @Override
        public ReadingStatus status() {
            return ReadingStatus.READING;
        }

        @Override
        public Reading start() {
            throw new BookRuleViolationException("book.reading.start.alreadyReading");
        }
    }

    record Finished(ReadDate date) implements Reading {

        public Finished {
            if (date == null) {
                throw new InvalidValueException("book.validation.readDate");
            }
        }

        @Override
        public ReadingStatus status() {
            return ReadingStatus.FINISHED;
        }

        @Override
        public Optional<ReadDate> finishedOn() {
            return Optional.of(date);
        }
    }
}
