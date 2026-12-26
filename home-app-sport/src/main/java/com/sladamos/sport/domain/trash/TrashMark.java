package com.sladamos.sport.domain.trash;

import java.time.LocalDate;
import java.util.Optional;

public record TrashMark(Optional<LocalDate> trashedOn) {

    private static final int DAYS_IN_TRASH = 30;

    public TrashMark {
        trashedOn = trashedOn == null ? Optional.empty() : trashedOn;
    }

    public boolean isInTrash() {
        return trashedOn.isPresent();
    }

    public TrashMark trashed(LocalDate day) {
        return isInTrash() ? this : new TrashMark(Optional.of(day));
    }

    public TrashMark restored() {
        return new TrashMark(Optional.empty());
    }

    public Optional<LocalDate> purgedOn() {
        return trashedOn.map(day -> day.plusDays(DAYS_IN_TRASH));
    }

    public boolean isDueForPurge(LocalDate today) {
        return purgedOn().filter(day -> !day.isAfter(today)).isPresent();
    }
}
