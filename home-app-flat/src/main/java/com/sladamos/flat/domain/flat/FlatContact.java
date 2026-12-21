package com.sladamos.flat.domain.flat;

import com.sladamos.flat.domain.exception.InvalidFlatValueException;

public record FlatContact(String value) {

    public static final int MAX_LENGTH = 200;

    public FlatContact {
        value = value == null ? "" : value.strip();
        if (value.length() > MAX_LENGTH) {
            throw new InvalidFlatValueException("flat.validation.contact");
        }
    }
}
