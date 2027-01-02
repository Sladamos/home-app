package com.sladamos.sport.domain.games.cs;

import java.util.List;

public interface SteamPlayer {

    SteamId resolve(SteamProfileAddress address, String key);

    SteamRecord read(SteamId steamId, String key);

    List<SteamPerson> people(List<SteamId> steamIds, String key);
}
