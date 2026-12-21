package com.sladamos.flat.domain.visit;

import com.sladamos.flat.domain.exception.InvalidFlatValueException;

public record VisitCheck(VisitCheckId id, VisitAnswer answer) {

    public VisitCheck {
        if (answer == null) {
            throw new InvalidFlatValueException("flat.validation.answer");
        }
    }
}
