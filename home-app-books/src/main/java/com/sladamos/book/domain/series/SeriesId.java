package com.sladamos.book.domain.series;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.UUID;

public record SeriesId(UUID value) {

    public SeriesId {
        if (value == null) {
            throw new InvalidValueException("book.validation.seriesId");
        }
    }
}
