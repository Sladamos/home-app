package com.sladamos.book.domain;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

public final class ReadDate {

    private final LocalDate value;

    private ReadDate(LocalDate value) {
        this.value = value;
    }

    public static ReadDate of(LocalDate value, Clock clock) {
        if (value == null || value.isAfter(LocalDate.now(clock))) {
            throw new InvalidValueException("book.validation.readDate");
        }
        return new ReadDate(value);
    }

    public LocalDate value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ReadDate that && value.equals(that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
