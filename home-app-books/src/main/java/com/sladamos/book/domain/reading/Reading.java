package com.sladamos.book.domain.reading;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import java.util.Optional;

public sealed interface Reading permits Reading.NotRead, Reading.InProgress, Reading.Finished {

    ReadingStatus status();

    Optional<ReadDate> finishedOn();

    Reading start();

    Reading finish(ReadDate date);

    Reading reset();

    record NotRead() implements Reading {

        @Override
        public ReadingStatus status() {
            return ReadingStatus.NOT_READ;
        }

        @Override
        public Optional<ReadDate> finishedOn() {
            return Optional.empty();
        }

        @Override
        public Reading start() {
            return new InProgress();
        }

        @Override
        public Reading finish(ReadDate date) {
            return new Finished(date);
        }

        @Override
        public Reading reset() {
            return new NotRead();
        }
    }

    record InProgress() implements Reading {

        @Override
        public ReadingStatus status() {
            return ReadingStatus.READING;
        }

        @Override
        public Optional<ReadDate> finishedOn() {
            return Optional.empty();
        }

        @Override
        public Reading start() {
            throw new BookRuleViolationException("book.reading.start.alreadyReading");
        }

        @Override
        public Reading finish(ReadDate date) {
            return new Finished(date);
        }

        @Override
        public Reading reset() {
            return new NotRead();
        }
    }

    record Finished(ReadDate date) implements Reading {

        public Finished() {
            this(null);
        }

        @Override
        public ReadingStatus status() {
            return ReadingStatus.FINISHED;
        }

        @Override
        public Optional<ReadDate> finishedOn() {
            return Optional.ofNullable(date);
        }

        @Override
        public Reading start() {
            return new InProgress();
        }

        @Override
        public Reading finish(ReadDate date) {
            return new Finished(date);
        }

        @Override
        public Reading reset() {
            return new NotRead();
        }
    }
}
