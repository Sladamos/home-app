package com.sladamos.trips.domain.person;

import com.sladamos.trips.domain.exception.InvalidTripsValueException;
import java.util.regex.Pattern;

public record PersonId(String value) {

    private static final Pattern ID = Pattern.compile("owner|[a-z][a-z0-9_]{0,62}");

    public static final PersonId OWNER = new PersonId("owner");

    public PersonId {
        if (value == null || !ID.matcher(value).matches()) {
            throw new InvalidTripsValueException("trips.validation.person");
        }
    }
}
