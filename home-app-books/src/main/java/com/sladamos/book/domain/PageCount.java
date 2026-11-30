package com.sladamos.book.domain;

public record PageCount(int value) {

    public PageCount {
        if (value < 0) {
            throw new InvalidValueException("book.validation.pages");
        }
    }
}
