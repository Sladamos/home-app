package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.time.LocalDate;

public record OperationNote(LocalDate date, String title, String description) {

    public static final int MAX_TITLE_LENGTH = 200;

    public static final int MAX_DESCRIPTION_LENGTH = 2000;

    public OperationNote {
        if (date == null) {
            throw new InvalidFinanceValueException("finance.validation.date");
        }
        title = title == null ? "" : title.strip();
        description = description == null ? "" : description.strip();
        if (title.length() > MAX_TITLE_LENGTH || description.length() > MAX_DESCRIPTION_LENGTH) {
            throw new InvalidFinanceValueException("finance.validation.text");
        }
    }
}
