package com.sladamos.book.domain;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.UUID;

public record BookId(UUID value) {

    public BookId {
        if (value == null) {
            throw new InvalidValueException("book.validation.id");
        }
    }
}
