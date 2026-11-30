package com.sladamos.book.domain.details;

import com.sladamos.book.domain.exception.InvalidValueException;

public record Description(String value) {

    private static final int MAX_LENGTH = 300;

    public Description {
        if (value == null || value.length() > MAX_LENGTH) {
            throw new InvalidValueException("book.validation.description");
        }
    }
}
