package com.sladamos.book.domain.series;

import com.sladamos.book.domain.details.NameKey;
import com.sladamos.book.domain.exception.InvalidValueException;

public record SeriesName(String value) {

    public static final int MAX_LENGTH = 120;

    public SeriesName {
        if (value == null || value.isBlank()) {
            throw new InvalidValueException("book.validation.seriesName");
        }
        value = value.strip();
        if (value.length() > MAX_LENGTH) {
            throw new InvalidValueException("book.validation.seriesName");
        }
    }

    public String key() {
        return new NameKey(value).value();
    }
}
