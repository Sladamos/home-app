package com.sladamos.book.domain.reading;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

public final class ReadDate {

    private final LocalDate value;

    public ReadDate(LocalDate value, Clock clock) {
        if (value == null || value.isAfter(LocalDate.now(clock))) {
            throw new InvalidValueException("book.validation.readDate");
        }
        this.value = value;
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
