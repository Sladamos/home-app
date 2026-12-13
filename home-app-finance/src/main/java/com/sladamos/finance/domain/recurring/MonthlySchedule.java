package com.sladamos.finance.domain.recurring;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.time.LocalDate;

public record MonthlySchedule(LocalDate firstDate, int bookedMonths) {

    public MonthlySchedule {
        if (firstDate == null || bookedMonths < 0) {
            throw new InvalidFinanceValueException("finance.validation.date");
        }
    }

    public LocalDate nextDate() {
        return firstDate.plusMonths(bookedMonths);
    }

    public MonthlySchedule afterBooking() {
        return new MonthlySchedule(firstDate, bookedMonths + 1);
    }
}
