package com.sladamos.book.domain.reading;

public enum ReadingStatus {
    NOT_READ,
    READING,
    FINISHED;

    public Reading restore(ReadDate readOn) {
        return switch (this) {
            case NOT_READ -> new Reading.NotRead();
            case READING -> new Reading.InProgress();
            case FINISHED -> new Reading.Finished(readOn);
        };
    }
}
