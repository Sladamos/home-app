package com.sladamos.sport.domain.swim;

import java.time.LocalDate;
import java.util.Optional;

public record SwimChanges(
        Optional<LocalDate> day,
        Optional<SwimPlace> place,
        Optional<SwimEffort> effort,
        Optional<SwimStyle> style,
        Optional<String> note) {

    public SwimDetails appliedTo(SwimDetails details) {
        return new SwimDetails(
                day.orElse(details.day()),
                place.orElse(details.place()),
                effort.orElse(details.effort()),
                style.orElse(details.style()),
                note.orElse(details.note()));
    }
}
