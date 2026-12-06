package com.sladamos.book.domain.statistics;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.time.LocalDate;
import java.time.Year;
import java.time.YearMonth;
import java.util.regex.Pattern;

public record AwardPeriod(String key) {

    private static final Pattern KEY = Pattern.compile("\\d{4}(-\\d{2})?");

    public AwardPeriod {
        if (key == null || !KEY.matcher(key).matches()) {
            throw new InvalidValueException("book.validation.awardPeriod");
        }
    }

    public AwardPeriod(YearMonth month) {
        this(month.toString());
    }

    public AwardPeriod(Year year) {
        this(year.toString());
    }

    public boolean covers(LocalDate date) {
        return date.toString().startsWith(key + "-");
    }
}
