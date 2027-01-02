package com.sladamos.sport.domain.games.cs;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

public record CsHabitReadings(Map<CsHabit, Double> values) {

    public static final CsHabitReadings NONE = new CsHabitReadings(Map.of());

    public CsHabitReadings {
        Map<CsHabit, Double> known = new EnumMap<>(CsHabit.class);
        if (values != null) {
            values.forEach((habit, value) -> {
                if (habit != null && value != null && Double.isFinite(value)) {
                    known.put(habit, value);
                }
            });
        }
        values = Map.copyOf(known);
    }

    public Optional<Double> of(CsHabit habit) {
        return Optional.ofNullable(values.get(habit));
    }
}
