package com.sladamos.organizer.domain.note;

import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;
import java.time.LocalDate;
import java.util.Optional;

public record StickyNote(StickyNoteId id, StickyNoteContent content, StickyNoteState state) {

    private static final int DAYS_IN_TRASH = 30;

    public StickyNote edited(StickyNoteContent newContent) {
        if (isInTrash()) {
            throw new OrganizerRuleViolationException("organizer.note.inTrash");
        }
        return new StickyNote(id, newContent, state);
    }

    public StickyNote movedTo(long position) {
        return new StickyNote(id, content, new StickyNoteState(position, state.addedOn(), state.trashedOn()));
    }

    public boolean isInTrash() {
        return state.trashedOn().isPresent();
    }

    public StickyNote trashed(LocalDate day) {
        return isInTrash() ? this : withTrashedOn(Optional.of(day));
    }

    public StickyNote restored() {
        return withTrashedOn(Optional.empty());
    }

    public Optional<LocalDate> purgedOn() {
        return state.trashedOn().map(day -> day.plusDays(DAYS_IN_TRASH));
    }

    public boolean isDueForPurge(LocalDate today) {
        return purgedOn().filter(day -> !day.isAfter(today)).isPresent();
    }

    private StickyNote withTrashedOn(Optional<LocalDate> trashedOn) {
        return new StickyNote(id, content, new StickyNoteState(state.position(), state.addedOn(), trashedOn));
    }
}
