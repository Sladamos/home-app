package com.sladamos.book.domain;

public record Title(String value) {

    public Title {
        if (value == null || value.isBlank()) {
            throw new InvalidValueException("book.validation.title");
        }
        value = value.strip();
    }
}
