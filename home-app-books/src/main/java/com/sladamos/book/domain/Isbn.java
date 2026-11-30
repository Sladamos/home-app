package com.sladamos.book.domain;

import java.util.Locale;

public record Isbn(String value) {

    public Isbn {
        if (value == null) {
            throw new InvalidValueException("book.validation.isbn");
        }
        value = value.strip().toUpperCase(Locale.ROOT);
        if (!isValidIsbn10(value) && !isValidIsbn13(value)) {
            throw new InvalidValueException("book.validation.isbn");
        }
    }

    private static boolean isValidIsbn10(String candidate) {
        if (!candidate.matches("\\d{9}[\\dX]")) {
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

    private static boolean isValidIsbn13(String candidate) {
        if (!candidate.matches("\\d{13}")) {
            return false;
        }
        int sum = 0;
        for (int position = 0; position < 13; position++) {
            int digit = candidate.charAt(position) - '0';
            sum += position % 2 == 0 ? digit : 3 * digit;
        }
        return sum % 10 == 0;
    }
}
