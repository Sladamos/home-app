package com.sladamos.finance.domain.recurring;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.time.LocalDate;
import java.time.YearMonth;

public record MonthlyRhythm(LocalDate startDate, int dayOfMonth) {

    private static final int LAST_DAY = 31;

    public MonthlyRhythm {
        if (startDate == null) {
            throw new InvalidFinanceValueException("finance.validation.date");
        }
        if (dayOfMonth < 1 || dayOfMonth > LAST_DAY) {
            throw new InvalidFinanceValueException("finance.validation.dayOfMonth");
        }
    }

    public LocalDate firstDateSince(YearMonth month) {
        LocalDate date = dateIn(month);
        YearMonth following = month.plusMonths(1);
        return date.isBefore(startDate) ? dateIn(following) : date;
    }

    private LocalDate dateIn(YearMonth month) {
        int day = Math.min(dayOfMonth, month.lengthOfMonth());
        return month.atDay(day);
    }
}
