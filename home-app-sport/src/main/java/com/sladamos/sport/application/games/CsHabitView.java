package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "SportCsHabitView",
        requiredProperties = {"habit", "you", "level", "pro", "lowest", "highest", "lowerIsBetter", "trend", "recent"})
public record CsHabitView(
        String habit,
        double you,
        double level,
        Double pro,
        double lowest,
        double highest,
        boolean lowerIsBetter,
        String trend,
        List<Double> recent) {

    public CsHabitView {
        recent = recent == null ? List.of() : List.copyOf(recent);
    }
}
