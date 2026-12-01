package com.sladamos.book.domain.reading;

public enum ReadingStatus {
    NOT_READ {
        @Override
        public Reading restore(ReadDate readOn) {
            return new Reading.NotRead();
        }
    },
    READING {
        @Override
        public Reading restore(ReadDate readOn) {
            return new Reading.InProgress();
        }
    },
    FINISHED {
        @Override
        public Reading restore(ReadDate readOn) {
            return new Reading.Finished(readOn);
        }
    };

    public abstract Reading restore(ReadDate readOn);
}
