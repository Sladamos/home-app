package com.sladamos.organizer.domain.checklist;

import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;
import java.time.LocalDate;
import java.util.Optional;

public record Checklist(ChecklistId id, ChecklistDetails details, ChecklistItems items, ChecklistState state) {

    private static final int DAYS_IN_TRASH = 30;

    public Checklist(ChecklistId id, ChecklistDetails details, ChecklistItems items) {
        this(id, details, items, new ChecklistState(Optional.empty(), Optional.empty()));
    }

    public Checklist edited(ChecklistDetails newDetails) {
        requireOpen();
        return new Checklist(id, newDetails, items, state);
    }

    public Checklist changed(ChecklistChanges changes) {
        requireOpen();
        ChecklistItems changedItems = items.changed(changes);
        return new Checklist(id, details, changedItems, state);
    }

    public Checklist archived(LocalDate day) {
        requireOutOfTrash();
        Optional<LocalDate> archivedOn = state.archivedOn().or(() -> Optional.of(day));
        return withState(new ChecklistState(archivedOn, state.trashedOn()));
    }

    public Checklist unarchived() {
        requireOutOfTrash();
        return withState(new ChecklistState(Optional.empty(), state.trashedOn()));
    }

    public Checklist trashed(LocalDate day) {
        Optional<LocalDate> trashedOn = state.trashedOn().or(() -> Optional.of(day));
        return withState(new ChecklistState(state.archivedOn(), trashedOn));
    }

    public Checklist restored() {
        return withState(new ChecklistState(state.archivedOn(), Optional.empty()));
    }

    public Optional<LocalDate> purgedOn() {
        return state.trashedOn().map(day -> day.plusDays(DAYS_IN_TRASH));
    }

    public boolean isDueForPurge(LocalDate today) {
        return purgedOn().filter(day -> !day.isAfter(today)).isPresent();
    }

    private void requireOpen() {
        requireOutOfTrash();
        if (state.archivedOn().isPresent()) {
            throw new OrganizerRuleViolationException("organizer.checklist.closed");
        }
    }

    private void requireOutOfTrash() {
        if (state.trashedOn().isPresent()) {
            throw new OrganizerRuleViolationException("organizer.checklist.closed");
        }
    }

    private Checklist withState(ChecklistState newState) {
        return new Checklist(id, details, items, newState);
    }
}
