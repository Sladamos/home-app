package com.sladamos.book.domain.details;

import com.sladamos.book.domain.exception.InvalidValueException;

public record Title(String value) {

    public Title {
        if (value == null || value.isBlank()) {
            throw new InvalidValueException("book.validation.title");
        }
        value = value.strip();
    }
}
