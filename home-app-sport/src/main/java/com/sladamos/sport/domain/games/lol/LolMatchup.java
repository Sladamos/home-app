package com.sladamos.sport.domain.games.lol;

import java.util.List;
import java.util.Optional;

public record LolMatchup(
        int championId, String position, List<Integer> allies, List<Integer> enemies, Optional<Integer> laneRival) {

    public LolMatchup {
        position = position == null ? "" : position;
        allies = allies == null ? List.of() : List.copyOf(allies);
        enemies = enemies == null ? List.of() : List.copyOf(enemies);
        laneRival = laneRival == null ? Optional.empty() : laneRival;
    }
}
