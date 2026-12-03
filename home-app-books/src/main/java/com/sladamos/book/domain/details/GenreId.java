package com.sladamos.book.domain.details;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.UUID;

public record GenreId(UUID value) {

    public GenreId {
        if (value == null) {
            throw new InvalidValueException("book.validation.genreId");
        }
    }
}
