package com.sladamos.sport.domain.sailing;

import com.sladamos.sport.domain.exception.InvalidSportValueException;

public record LogbookEntry(LogbookEntryId id, LogbookNote note) {

    public LogbookEntry {
        if (id == null || note == null) {
            throw new InvalidSportValueException("sport.validation.logbookText");
        }
    }
}
