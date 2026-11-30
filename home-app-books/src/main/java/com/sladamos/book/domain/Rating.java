package com.sladamos.book.domain;

public record Rating(int value) {

    private static final int MIN = 1;

    private static final int MAX = 5;

    public Rating {
        if (value < MIN || value > MAX) {
            throw new InvalidValueException("book.validation.rating");
        }
    }
}
