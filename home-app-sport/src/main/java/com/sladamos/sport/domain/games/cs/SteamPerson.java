package com.sladamos.sport.domain.games.cs;

public record SteamPerson(SteamId steamId, String name, String avatar) {

    public SteamPerson {
        name = name == null ? "" : name;
        avatar = avatar == null ? "" : avatar;
    }
}
