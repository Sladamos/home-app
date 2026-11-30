package com.sladamos.book.domain.reading;

public enum ReadingStatus {
    NOT_READ,
    READING,
    FINISHED;

    public ReadingState restore(ReadDate readOn) {
        return switch (this) {
            case NOT_READ -> new NotRead();
            case READING -> new ReadingInProgress();
            case FINISHED -> new ReadingFinished(readOn);
        };
    }
}
