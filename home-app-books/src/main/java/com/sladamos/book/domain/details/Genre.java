package com.sladamos.book.domain.details;

import com.sladamos.book.domain.exception.InvalidValueException;

public record Genre(String value) {

    public Genre {
        if (value == null || new GenreKey(value).isEmpty()) {
            throw new InvalidValueException("book.validation.genre");
        }
        if (value.contains(",")) {
            throw new InvalidValueException("book.validation.genreComma");
        }
        value = value.strip();
    }

    public String key() {
        return new GenreKey(value).value();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Genre that && key().equals(that.key());
    }

    @Override
    public int hashCode() {
        return key().hashCode();
    }
}
