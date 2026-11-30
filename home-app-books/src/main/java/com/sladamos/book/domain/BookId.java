package com.sladamos.book.domain;

import java.util.UUID;

public record BookId(UUID value) {

    public BookId {
        if (value == null) {
            throw new InvalidValueException("book.validation.id");
        }
    }
}
