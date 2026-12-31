package com.sladamos.trips.domain;

import com.sladamos.trips.domain.exception.InvalidTripsValueException;
import java.util.Locale;

public record TripLink(String value) {

    private static final int LONGEST = 1000;

    public TripLink {
        value = value == null ? "" : value.strip();
        String lower = value.toLowerCase(Locale.ROOT);
        boolean web = lower.startsWith("https://") || lower.startsWith("http://");
        if (!value.isEmpty()
                && (!web || value.length() > LONGEST || value.chars().anyMatch(Character::isWhitespace))) {
            throw new InvalidTripsValueException("trips.validation.link");
        }
    }
}
