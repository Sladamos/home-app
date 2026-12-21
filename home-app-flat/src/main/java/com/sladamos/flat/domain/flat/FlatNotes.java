package com.sladamos.flat.domain.flat;

import com.sladamos.flat.domain.exception.InvalidFlatValueException;

public record FlatNotes(String value) {

    public static final int MAX_LENGTH = 5000;

    public FlatNotes {
        value = value == null ? "" : value.strip();
        if (value.length() > MAX_LENGTH) {
            throw new InvalidFlatValueException("flat.validation.notes");
        }
    }
}
