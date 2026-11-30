package com.sladamos.book.domain;

import java.util.UUID;

public record CoverId(UUID value) {

    public CoverId {
        if (value == null) {
            throw new InvalidValueException("book.validation.cover");
        }
    }
}
