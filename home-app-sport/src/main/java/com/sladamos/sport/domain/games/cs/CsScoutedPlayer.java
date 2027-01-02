package com.sladamos.sport.domain.games.cs;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public record CsScoutedPlayer(
        SteamId steamId,
        Optional<Integer> faceitLevel,
        CsHabitReadings habits,
        List<SteamId> teammates,
        Instant readAt) {

    public static final int TOP_LEVEL = 10;

    public CsScoutedPlayer {
        faceitLevel = faceitLevel == null ? Optional.empty() : faceitLevel;
        habits = habits == null ? CsHabitReadings.NONE : habits;
        teammates = teammates == null ? List.of() : List.copyOf(teammates);
    }

    public boolean pro() {
        return faceitLevel.orElse(0) >= TOP_LEVEL;
    }
}
