package com.sladamos.book.domain;

public record Person(String name) {

    public Person {
        if (name == null || name.isBlank()) {
            throw new InvalidValueException("book.validation.person");
        }
        name = name.strip();
    }
}
