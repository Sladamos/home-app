package com.sladamos.book.domain.details;

import com.sladamos.book.domain.exception.InvalidValueException;

public record Volume(int number, int count) {

    public static final int MAX_VOLUMES = 99;

    public Volume {
        if (number < 1 || count < 1 || count > MAX_VOLUMES || number > count) {
            throw new InvalidValueException("book.validation.volume");
        }
    }
}
