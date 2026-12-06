package com.sladamos.book.domain.statistics;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.math.BigDecimal;
import java.math.RoundingMode;

public record ReadingFactor(BigDecimal value) {

    private static final BigDecimal MIN = new BigDecimal("0.1");

    private static final BigDecimal MAX = new BigDecimal("3.0");

    public ReadingFactor {
        if (value == null || value.compareTo(MIN) < 0 || value.compareTo(MAX) > 0) {
            throw new InvalidValueException("book.validation.readingFactor");
        }
        value = value.setScale(1, RoundingMode.HALF_UP);
    }

    public ReadingFactor(String value) {
        this(new BigDecimal(value));
    }
}
