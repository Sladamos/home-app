package com.sladamos.flat.domain.person;

import com.sladamos.flat.domain.exception.InvalidFlatValueException;

public record PersonName(String value) {

    public static final int MAX_LENGTH = 40;

    public PersonName {
        value = value == null ? "" : value.strip();
        if (value.isEmpty() || value.length() > MAX_LENGTH) {
            throw new InvalidFlatValueException("flat.validation.person");
        }
    }
}
