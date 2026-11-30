package com.sladamos.book.domain.details;

import com.sladamos.book.domain.exception.InvalidValueException;

public record Rating(int value) {

    private static final int MIN = 1;

    private static final int MAX = 5;

    public Rating {
        if (value < MIN || value > MAX) {
            throw new InvalidValueException("book.validation.rating");
        }
    }
}
