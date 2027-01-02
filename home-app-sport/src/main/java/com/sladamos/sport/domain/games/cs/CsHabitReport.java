package com.sladamos.sport.domain.games.cs;

import java.util.List;

public record CsHabitReport(List<CsHabitStanding> weaknesses, List<CsHabitStanding> strengths, int proPlayers) {

    public CsHabitReport {
        weaknesses = weaknesses == null ? List.of() : List.copyOf(weaknesses);
        strengths = strengths == null ? List.of() : List.copyOf(strengths);
    }
}
