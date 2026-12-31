package com.sladamos.trips.domain;

import com.sladamos.trips.domain.person.PersonId;
import java.time.Instant;
import java.time.LocalDate;

public record Change<T>(T value, Changer changer) {

    public PersonId by() {
        return changer.by();
    }

    public Instant at() {
        return changer.at();
    }

    public LocalDate on() {
        return changer.on();
    }
}
