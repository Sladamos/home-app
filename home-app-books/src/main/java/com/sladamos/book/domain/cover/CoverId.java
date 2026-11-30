package com.sladamos.book.domain.cover;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.UUID;

public record CoverId(UUID value) {

    public CoverId {
        if (value == null) {
            throw new InvalidValueException("book.validation.cover");
        }
    }
}
