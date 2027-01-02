package com.sladamos.sport.domain.games.cs;

import java.util.List;
import java.util.Optional;

public record CsHabitStanding(
        CsHabit habit,
        double you,
        double level,
        Optional<Double> pro,
        double score,
        CsHabitTrend trend,
        List<Double> recent) {

    public CsHabitStanding {
        pro = pro == null ? Optional.empty() : pro;
        recent = recent == null ? List.of() : List.copyOf(recent);
    }
}
