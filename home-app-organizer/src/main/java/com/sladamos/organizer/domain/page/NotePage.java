package com.sladamos.organizer.domain.page;

import java.time.LocalDate;
import java.util.Optional;

public record NotePage(NotePageId id, NotePageTitle title, NotePagePlace place, NotePageState state) {

    private static final int DAYS_IN_TRASH = 30;

    public NotePage(NotePageId id, NotePageTitle title, NotePagePlace place) {
        this(id, title, place, new NotePageState(false, Optional.empty()));
    }

    public NotePage titled(NotePageTitle newTitle) {
        return new NotePage(id, newTitle, place, state);
    }

    public NotePage placed(NotePagePlace newPlace) {
        return new NotePage(id, title, newPlace, state);
    }

    public NotePage pinned(boolean pinned) {
        return new NotePage(id, title, place, new NotePageState(pinned, state.trashedOn()));
    }

    public boolean isInTrash() {
        return state.trashedOn().isPresent();
    }

    public NotePage trashed(LocalDate day) {
        return isInTrash() ? this : withTrashedOn(Optional.of(day));
    }

    public NotePage restored() {
        return withTrashedOn(Optional.empty());
    }

    public Optional<LocalDate> purgedOn() {
        return state.trashedOn().map(day -> day.plusDays(DAYS_IN_TRASH));
    }

    public boolean isDueForPurge(LocalDate today) {
        return purgedOn().filter(day -> !day.isAfter(today)).isPresent();
    }

    private NotePage withTrashedOn(Optional<LocalDate> trashedOn) {
        return new NotePage(id, title, place, new NotePageState(state.pinned(), trashedOn));
    }
}
