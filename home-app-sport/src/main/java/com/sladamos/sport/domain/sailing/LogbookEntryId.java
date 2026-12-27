package com.sladamos.sport.domain.sailing;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.UUID;

public record LogbookEntryId(UUID value) {

    public LogbookEntryId {
        if (value == null) {
            throw new InvalidSportValueException("sport.validation.id");
        }
    }
}
