package com.sladamos.trips.domain;

import com.sladamos.trips.domain.exception.TripsConflictException;

public record Version(int value) {

    public static final Version FIRST = new Version(1);

    public Version next() {
        return new Version(value + 1);
    }

    public void mustMatch(Version expected) {
        if (expected.value != value) {
            throw new TripsConflictException("trips.conflict");
        }
    }
}
