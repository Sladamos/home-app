package com.sladamos.sport.domain.games.lol;

import java.util.List;

public record LolRank(LolQueue queue, LolTier tier, String division, int points, int wins, int losses) {

    private static final List<String> DIVISIONS = List.of("IV", "III", "II", "I");
    private static final int TIER_POINTS = 400;
    private static final int DIVISION_POINTS = 100;

    public LolRank {
        division = tier.divided() && DIVISIONS.contains(division) ? division : tier.divided() ? "IV" : "";
    }

    public int score() {
        if (!tier.divided()) {
            return LolTier.MASTER.ordinal() * TIER_POINTS + points;
        }
        return tier.ordinal() * TIER_POINTS + DIVISIONS.indexOf(division) * DIVISION_POINTS + points;
    }

    public int games() {
        return wins + losses;
    }
}
