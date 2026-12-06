package com.sladamos.book.domain.statistics;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.time.Year;
import java.util.Optional;

public record ReadingChallenge(Year year, int books, Integer pages) {

    private static final int MAX_BOOKS = 1000;

    private static final int MAX_PAGES = 1_000_000;

    public ReadingChallenge {
        if (year == null || books < 1 || books > MAX_BOOKS) {
            throw new InvalidValueException("book.validation.challenge");
        }
        if (pages != null && (pages < 1 || pages > MAX_PAGES)) {
            throw new InvalidValueException("book.validation.challenge");
        }
    }

    public Optional<Integer> pageGoal() {
        return Optional.ofNullable(pages);
    }
}
