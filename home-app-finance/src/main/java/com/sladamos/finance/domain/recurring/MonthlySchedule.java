package com.sladamos.finance.domain.recurring;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.time.LocalDate;
import java.time.YearMonth;

public record MonthlySchedule(MonthlyRhythm rhythm, LocalDate nextDate) {

    public MonthlySchedule {
        if (nextDate == null) {
            throw new InvalidFinanceValueException("finance.validation.date");
        }
    }

    public MonthlySchedule afterBooking() {
        YearMonth following = nextMonth().plusMonths(1);
        LocalDate followingDate = rhythm.firstDateSince(following);
        return new MonthlySchedule(rhythm, followingDate);
    }

    public boolean isBookedIn(YearMonth month) {
        return month.isBefore(nextMonth());
    }

    public boolean waitsIn(YearMonth month, LocalDate today) {
        return month.equals(nextMonth()) && !nextDate.isAfter(today);
    }

    public YearMonth nextMonth() {
        return YearMonth.from(nextDate);
    }
}
