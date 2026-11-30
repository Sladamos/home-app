package com.sladamos.book.domain.details;

import com.sladamos.book.domain.exception.InvalidValueException;

public record PageCount(int value) {

    public PageCount {
        if (value < 0) {
            throw new InvalidValueException("book.validation.pages");
        }
    }
}
