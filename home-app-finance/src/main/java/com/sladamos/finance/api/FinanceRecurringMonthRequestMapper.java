package com.sladamos.finance.api;

import com.sladamos.finance.api.request.BookRecurringMonthRequest;
import com.sladamos.finance.api.request.RecurringPlanRequest;
import com.sladamos.finance.application.recurring.PlannedRhythm;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.recurring.BookedMonth;
import com.sladamos.finance.domain.recurring.MonthlyRhythm;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import org.springframework.stereotype.Component;

@Component
public class FinanceRecurringMonthRequestMapper {

    public YearMonth month(String month) {
        try {
            return YearMonth.parse(month);
        } catch (DateTimeParseException exception) {
            throw new InvalidFinanceValueException("finance.validation.month");
        }
    }

    public BookedMonth bookedMonth(String month, BookRecurringMonthRequest request) {
        YearMonth bookedMonth = month(month);
        if (request.amount() == null) {
            throw new InvalidFinanceValueException("finance.validation.amount");
        }
        MoneyAmount amount = new MoneyAmount(request.amount());
        return new BookedMonth(bookedMonth, request.date(), amount);
    }

    public PlannedRhythm plannedRhythm(RecurringPlanRequest request) {
        if (request.dayOfMonth() == null) {
            throw new InvalidFinanceValueException("finance.validation.dayOfMonth");
        }
        MonthlyRhythm rhythm = new MonthlyRhythm(request.startDate(), request.dayOfMonth());
        return new PlannedRhythm(rhythm, request.resumedFrom());
    }
}
