package com.sladamos.flat.domain.flat;

import com.sladamos.flat.domain.exception.InvalidFlatValueException;

public record FlatName(String value) {

    public static final int MAX_LENGTH = 120;

    public FlatName {
        value = value == null ? "" : value.replaceAll("\\s+", " ").strip();
        if (value.isEmpty() || value.length() > MAX_LENGTH) {
            throw new InvalidFlatValueException("flat.validation.name");
        }
    }
}
