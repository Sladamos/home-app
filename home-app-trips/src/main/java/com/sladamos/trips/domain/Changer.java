package com.sladamos.trips.domain;

import com.sladamos.trips.domain.person.PersonId;
import java.time.Instant;
import java.time.LocalDate;

public record Changer(PersonId by, Instant at, LocalDate on) {}
