package com.sladamos.book.domain.details;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Locale;
import java.util.Objects;

public final class Isbn {

    private static final String WRITTEN_FORMAT = "[\\dX]+([ -][\\dX]+)*";

    private static final String SEPARATORS = "[ -]";

    private static final String ISBN_10_DIGITS = "\\d{9}[\\dX]";

    private static final String ISBN_13_DIGITS = "\\d{13}";

    private static final String ISBN_13_PREFIX = "978";

    private static final int ISBN_13_LENGTH = 13;

    private static final int ISBN_10_BODY_LENGTH = 9;

    private final String value;

    private final String digits;

    public Isbn(String value) {
        if (value == null) {
            throw new InvalidValueException("book.validation.isbn");
        }
        String written = value.strip().toUpperCase(Locale.ROOT);
        String candidateDigits = written.replaceAll(SEPARATORS, "");
        if (!written.matches(WRITTEN_FORMAT) || !isValidIsbn10(candidateDigits) && !isValidIsbn13(candidateDigits)) {
            throw new InvalidValueException("book.validation.isbn");
        }
        this.value = written;
        this.digits = candidateDigits;
    }

    public String value() {
        return value;
    }

    public String digits() {
        return digits;
    }

    public String isbn13Digits() {
        if (digits.length() == ISBN_13_LENGTH) {
            return digits;
        }
        String body = ISBN_13_PREFIX + digits.substring(0, ISBN_10_BODY_LENGTH);
        return body + isbn13CheckDigitOf(body);
    }

    private int isbn13CheckDigitOf(String body) {
        int sum = 0;
        for (int position = 0; position < body.length(); position++) {
            int digit = body.charAt(position) - '0';
            sum += position % 2 == 0 ? digit : 3 * digit;
        }
        return (10 - sum % 10) % 10;
    }

    private boolean isValidIsbn10(String candidate) {
        if (!candidate.matches(ISBN_10_DIGITS)) {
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
        if (!candidate.matches(ISBN_13_DIGITS)) {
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
