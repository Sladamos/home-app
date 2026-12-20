package com.sladamos.organizer.domain.checklist;

import java.util.List;
import java.util.Set;

public record ChecklistChanges(List<ChecklistItemChange> changes, Set<ChecklistItemId> removedIds) {

    public ChecklistChanges {
        changes = List.copyOf(changes);
        removedIds = Set.copyOf(removedIds);
    }
}
