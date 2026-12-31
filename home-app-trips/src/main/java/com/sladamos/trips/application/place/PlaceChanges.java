package com.sladamos.trips.application.place;

import com.sladamos.trips.domain.Version;
import java.time.LocalTime;
import java.util.Optional;

/** An empty optional keeps the old value; a present but empty inner optional clears it. */
public record PlaceChanges(
        Version version,
        Optional<String> name,
        Optional<Optional<LocalTime>> time,
        Optional<String> note,
        Optional<String> link) {}
