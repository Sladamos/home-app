package com.sladamos.sport.domain.games.lol;

import java.util.List;

public record LolLivePlayer(
        String puuid, String riotId, int championId, int team, int profileIcon, List<Integer> spells) {

    public LolLivePlayer {
        riotId = riotId == null ? "" : riotId;
        spells = spells == null ? List.of() : List.copyOf(spells);
    }
}
