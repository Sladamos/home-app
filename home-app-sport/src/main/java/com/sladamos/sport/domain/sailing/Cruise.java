package com.sladamos.sport.domain.sailing;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.trash.TrashMark;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public record Cruise(CruiseId id, CruiseDetails details, List<LogbookEntry> logbook, TrashMark trash) {

    public static final int MOST_ENTRIES = 1000;

    public Cruise {
        logbook = logbook == null
                ? List.of()
                : logbook.stream()
                        .sorted(Comparator.comparing(entry -> entry.note().at()))
                        .toList();
        if (logbook.size() > MOST_ENTRIES) {
            throw new InvalidSportValueException("sport.validation.logbook");
        }
    }

    public Cruise changed(CruiseDetails newDetails) {
        requireOutsideTrash();
        return new Cruise(id, newDetails, logbook, trash);
    }

    public Cruise withEntry(LogbookEntry entry) {
        requireOutsideTrash();
        Stream<LogbookEntry> others =
                logbook.stream().filter(known -> !known.id().equals(entry.id()));
        List<LogbookEntry> entries = Stream.concat(others, Stream.of(entry)).toList();
        return new Cruise(id, details, entries, trash);
    }

    public Cruise withoutEntry(LogbookEntryId entryId) {
        requireOutsideTrash();
        List<LogbookEntry> entries =
                logbook.stream().filter(known -> !known.id().equals(entryId)).toList();
        if (entries.size() == logbook.size()) {
            throw new SportNotFoundException("sport.entry.notFound");
        }
        return new Cruise(id, details, entries, trash);
    }

    public boolean holds(LogbookEntryId entryId) {
        return logbook.stream().anyMatch(entry -> entry.id().equals(entryId));
    }

    public Cruise trashed(LocalDate day) {
        return new Cruise(id, details, logbook, trash.trashed(day));
    }

    public Cruise restored() {
        return new Cruise(id, details, logbook, trash.restored());
    }

    private void requireOutsideTrash() {
        if (trash.isInTrash()) {
            throw new SportRuleViolationException("sport.entry.inTrash");
        }
    }
}
