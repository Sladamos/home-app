package com.sladamos.trips.domain.cost;

import com.sladamos.trips.domain.exception.InvalidTripsValueException;

/** In hundredths of the currency, such as grosze or cents. */
public record Money(long hundredths, CurrencyCode currency) {

    private static final long HIGHEST = 100_000_000_00L;

    public Money {
        if (hundredths <= 0 || hundredths > HIGHEST) {
            throw new InvalidTripsValueException("trips.validation.amount");
        }
    }
}
