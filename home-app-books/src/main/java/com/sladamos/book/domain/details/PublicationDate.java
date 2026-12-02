package com.sladamos.book.domain.details;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.time.LocalDate;
import java.util.Optional;

public record PublicationDate(int year, LocalDate day) {

    public static final int FIRST_YEAR = 1;

    public static final int LAST_YEAR = 9999;

    public PublicationDate {
        if (year < FIRST_YEAR || year > LAST_YEAR) {
            throw new InvalidValueException("book.validation.publicationYear");
        }
        if (day != null && day.getYear() != year) {
            throw new InvalidValueException("book.validation.publicationDate");
        }
    }

    public PublicationDate(int year) {
        this(year, null);
    }

    public PublicationDate(LocalDate day) {
        this(day.getYear(), day);
    }

    public Optional<LocalDate> exactDay() {
        return Optional.ofNullable(day);
    }
}
