package com.sladamos.sport.domain.games.lol;

import java.util.List;

public record LolParticipant(
        String puuid,
        String riotId,
        int profileIcon,
        String champion,
        int team,
        boolean win,
        String position,
        LolLine line,
        List<Integer> items,
        List<Integer> spells,
        int keystone,
        int largestMultiKill) {

    public LolParticipant {
        riotId = riotId == null ? "" : riotId;
        champion = champion == null ? "" : champion;
        position = position == null ? "" : position;
        items = items == null ? List.of() : items.stream().filter(item -> item > 0).toList();
        spells = spells == null ? List.of() : List.copyOf(spells);
    }
}
