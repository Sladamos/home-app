package com.sladamos.sport.domain.games.lol;

public record LolLivePlayer(String puuid, String riotId, int championId, int team, int profileIcon) {

    public LolLivePlayer {
        riotId = riotId == null ? "" : riotId;
    }
}
