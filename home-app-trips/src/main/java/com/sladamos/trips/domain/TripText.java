package com.sladamos.trips.domain;

import com.sladamos.trips.domain.exception.InvalidTripsValueException;

public record TripText(String value) {

    public TripText {
        value = value == null ? "" : value.strip();
    }

    public TripText required(String messageKey) {
        if (value.isEmpty()) {
            throw new InvalidTripsValueException(messageKey);
        }
        return this;
    }

    public TripText atMost(int longest) {
        if (value.length() > longest) {
            throw new InvalidTripsValueException("trips.validation.tooLong");
        }
        return this;
    }
}
