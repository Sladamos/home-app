package com.sladamos.book.domain;

public record Publisher(String name) {

    public Publisher {
        if (name == null || name.isBlank()) {
            throw new InvalidValueException("book.validation.publisher");
        }
        name = name.strip();
    }
}
