package com.sladamos.flat.domain.flat;

import java.time.LocalDate;
import java.util.Optional;

public record Flat(FlatId id, FlatDetails details, FlatCosts costs, FlatFeatures features, FlatState state) {

    public static final int DAYS_IN_TRASH = 30;

    public Flat withNotes(FlatNotes notes) {
        return new Flat(id, details.withNotes(notes), costs, features, state);
    }

    public Flat withStatus(FlatStatus status) {
        return new Flat(id, details, costs, features, state.withStatus(status));
    }

    public Flat trashed(LocalDate today) {
        return new Flat(id, details, costs, features, state.withTrashedOn(Optional.of(today)));
    }

    public Flat restored() {
        return new Flat(id, details, costs, features, state.withTrashedOn(Optional.empty()));
    }

    public Optional<LocalDate> purgedOn() {
        return state.trashedOn().map(day -> day.plusDays(DAYS_IN_TRASH));
    }

    public boolean isDueForPurge(LocalDate today) {
        return purgedOn().filter(day -> !day.isAfter(today)).isPresent();
    }
}
