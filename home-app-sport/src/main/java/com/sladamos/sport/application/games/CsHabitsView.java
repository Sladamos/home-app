package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "SportCsHabitsView",
        requiredProperties = {"weaknesses", "strengths", "proPlayers"})
public record CsHabitsView(List<CsHabitView> weaknesses, List<CsHabitView> strengths, int proPlayers) {

    public CsHabitsView {
        weaknesses = weaknesses == null ? List.of() : List.copyOf(weaknesses);
        strengths = strengths == null ? List.of() : List.copyOf(strengths);
    }
}
