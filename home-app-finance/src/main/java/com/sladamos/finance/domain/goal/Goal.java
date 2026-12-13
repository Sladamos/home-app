package com.sladamos.finance.domain.goal;

import java.util.List;
import java.util.stream.Stream;

public record Goal(GoalId id, GoalDetails details, List<GoalEntry> entries) {

    public Goal {
        entries = List.copyOf(entries);
    }

    public Goal withDetails(GoalDetails newDetails) {
        return new Goal(id, newDetails, entries);
    }

    public Goal withEntry(GoalEntry entry) {
        Goal others = withoutEntry(entry.id());
        List<GoalEntry> changed =
                Stream.concat(others.entries().stream(), Stream.of(entry)).toList();
        return new Goal(id, details, changed);
    }

    public Goal withoutEntry(GoalEntryId removed) {
        List<GoalEntry> kept =
                entries.stream().filter(entry -> !entry.id().equals(removed)).toList();
        return new Goal(id, details, kept);
    }

    public boolean hasEntry(GoalEntryId entryId) {
        return entries.stream().anyMatch(entry -> entry.id().equals(entryId));
    }
}
