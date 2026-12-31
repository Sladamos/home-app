package com.sladamos.trips.domain.cost;

import com.sladamos.trips.domain.exception.InvalidTripsValueException;
import java.util.Locale;
import java.util.regex.Pattern;

public record CurrencyCode(String value) {

    private static final Pattern CODE = Pattern.compile("[A-Z]{3}");

    public static final CurrencyCode PLN = new CurrencyCode("PLN");

    public CurrencyCode {
        value = value == null ? "" : value.strip().toUpperCase(Locale.ROOT);
        if (!CODE.matcher(value).matches()) {
            throw new InvalidTripsValueException("trips.validation.currency");
        }
    }

    public boolean isZloty() {
        return PLN.value.equals(value);
    }
}
