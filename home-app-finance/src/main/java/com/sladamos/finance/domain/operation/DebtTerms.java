package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.time.LocalDate;

public record DebtTerms(String person, LocalDate dueDate) {

    public static final int MAX_PERSON_LENGTH = 60;

    public DebtTerms {
        person = person == null ? "" : person.strip();
        if (person.isEmpty() || person.length() > MAX_PERSON_LENGTH) {
            throw new InvalidFinanceValueException("finance.validation.person");
        }
    }

    public boolean isDueBefore(LocalDate date) {
        return dueDate != null && dueDate.isBefore(date);
    }
}
