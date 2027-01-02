package com.sladamos.sport.domain.games.cs;

import java.util.List;
import java.util.Optional;

public record LeetifyProfile(
        SteamId steamId,
        Optional<Integer> faceitLevel,
        boolean banned,
        CsHabitReadings habits,
        List<SteamId> teammates) {

    public LeetifyProfile {
        faceitLevel = faceitLevel == null ? Optional.empty() : faceitLevel;
        habits = habits == null ? CsHabitReadings.NONE : habits;
        teammates = teammates == null ? List.of() : List.copyOf(teammates);
    }
}
