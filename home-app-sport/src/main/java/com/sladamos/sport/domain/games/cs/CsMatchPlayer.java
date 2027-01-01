package com.sladamos.sport.domain.games.cs;

public record CsMatchPlayer(
        SteamId steamId,
        String name,
        int team,
        int kills,
        int deaths,
        int assists,
        double damagePerRound,
        int headshotKills,
        CsMultikills multikills,
        int mvps) {

    public CsMatchPlayer {
        name = name == null ? "" : name;
        multikills = multikills == null ? new CsMultikills(0, 0, 0) : multikills;
    }

    public int headshotShare() {
        return kills == 0 ? 0 : Math.round(headshotKills * 100f / kills);
    }
}
