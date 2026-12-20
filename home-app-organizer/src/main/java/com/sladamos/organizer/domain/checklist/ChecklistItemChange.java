package com.sladamos.organizer.domain.checklist;

import java.util.Optional;

public record ChecklistItemChange(
        ChecklistItemId id, Optional<ChecklistItemText> text, Optional<Boolean> checked, Optional<Long> position) {

    public ChecklistItem appliedTo(ChecklistItem item) {
        ChecklistItemState state = item.state();
        ChecklistItemState newState =
                new ChecklistItemState(position.orElse(state.position()), checked.orElse(state.checked()));
        return new ChecklistItem(item.id(), text.orElse(item.text()), newState);
    }

    public Optional<ChecklistItem> newItemAt(long freePosition) {
        ChecklistItemState state = new ChecklistItemState(position.orElse(freePosition), checked.orElse(false));
        return text.map(written -> new ChecklistItem(id, written, state));
    }
}
