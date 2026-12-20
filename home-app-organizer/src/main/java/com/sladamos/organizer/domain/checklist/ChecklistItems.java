package com.sladamos.organizer.domain.checklist;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public record ChecklistItems(List<ChecklistItem> items) {

    public static final int MOST_ITEMS = 200;

    private static final Comparator<ChecklistItem> BY_POSITION =
            Comparator.comparingLong(item -> item.state().position());

    public ChecklistItems {
        items = items.stream().sorted(BY_POSITION).toList();
        if (items.size() > MOST_ITEMS) {
            throw new InvalidOrganizerValueException("organizer.validation.checklistItems");
        }
    }

    public ChecklistItems changed(ChecklistChanges changes) {
        Map<ChecklistItemId, ChecklistItem> changedItems = new LinkedHashMap<>();
        items.stream()
                .filter(item -> !changes.removedIds().contains(item.id()))
                .forEach(item -> changedItems.put(item.id(), item));
        for (ChecklistItemChange change : changes.changes()) {
            long freePosition = positionAfter(changedItems);
            Optional.ofNullable(changedItems.get(change.id()))
                    .map(change::appliedTo)
                    .or(() -> change.newItemAt(freePosition))
                    .ifPresent(item -> changedItems.put(item.id(), item));
        }
        return new ChecklistItems(List.copyOf(changedItems.values()));
    }

    public ChecklistItems copy() {
        List<ChecklistItem> copies = items.stream().map(this::copyOf).toList();
        return new ChecklistItems(copies);
    }

    private ChecklistItem copyOf(ChecklistItem item) {
        ChecklistItemId id = new ChecklistItemId(UUID.randomUUID());
        ChecklistItemState state = new ChecklistItemState(item.state().position(), false);
        return new ChecklistItem(id, item.text(), state);
    }

    private long positionAfter(Map<ChecklistItemId, ChecklistItem> changedItems) {
        return changedItems.values().stream()
                        .mapToLong(item -> item.state().position())
                        .max()
                        .orElse(-1)
                + 1;
    }
}
