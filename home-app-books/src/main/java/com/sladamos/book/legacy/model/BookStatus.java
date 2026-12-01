package com.sladamos.book.legacy.model;

import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.reading.ReadingStatus;

public enum BookStatus {
    ON_SHELF(CopyStatus.ON_SHELF, ReadingStatus.NOT_READ),
    WANT_TO_READ(CopyStatus.WISHLIST, ReadingStatus.NOT_READ),
    CURRENTLY_READING(CopyStatus.ON_SHELF, ReadingStatus.READING),
    FINISHED_READING(CopyStatus.ON_SHELF, ReadingStatus.FINISHED),
    BORROWED(CopyStatus.LENT_TO, ReadingStatus.NOT_READ);

    private final CopyStatus copyStatus;
    private final ReadingStatus readingStatus;

    BookStatus(CopyStatus copyStatus, ReadingStatus readingStatus) {
        this.copyStatus = copyStatus;
        this.readingStatus = readingStatus;
    }

    public CopyStatus copyStatus() {
        return copyStatus;
    }

    public ReadingStatus readingStatus() {
        return readingStatus;
    }
}
