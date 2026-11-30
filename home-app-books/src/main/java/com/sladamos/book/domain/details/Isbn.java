package com.sladamos.book.domain.details;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Locale;
import java.util.Objects;

public final class Isbn {

    private static final String ISBN_10_FORMAT = "\\d{9}[\\dX]";

    private static final String ISBN_13_FORMAT = "\\d{13}";

    private final String value;

    public Isbn(String value) {
        if (value == null) {
            throw new InvalidValueException("book.validation.isbn");
        }
        String candidate = value.strip().toUpperCase(Locale.ROOT);
        if (!isValidIsbn10(candidate) && !isValidIsbn13(candidate)) {
            throw new InvalidValueException("book.validation.isbn");
        }
        this.value = candidate;
    }

    public String value() {
        return value;
    }

    private boolean isValidIsbn10(String candidate) {
        if (!candidate.matches(ISBN_10_FORMAT)) {
            return false;
        }
        int sum = 0;
        for (int position = 0; position < 10; position++) {
            char character = candidate.charAt(position);
            int digit = character == 'X' ? 10 : character - '0';
            sum += (10 - position) * digit;
        }
        return sum % 11 == 0;
    }

    private boolean isValidIsbn13(String candidate) {
        if (!candidate.matches(ISBN_13_FORMAT)) {
            return false;
        }
        int sum = 0;
        for (int position = 0; position < 13; position++) {
            int digit = candidate.charAt(position) - '0';
            sum += position % 2 == 0 ? digit : 3 * digit;
        }
        return sum % 10 == 0;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Isbn that && value.equals(that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
