package com.sladamos.book.domain;

public record AuthorName(String value) {

    public AuthorName {
        if (value == null || value.isBlank()) {
            throw new InvalidValueException("author.validation.name");
        }
        value = value.strip();
    }

    public String key() {
        return new NameKey(value).value();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof AuthorName that && key().equals(that.key());
    }

    @Override
    public int hashCode() {
        return key().hashCode();
    }
}
