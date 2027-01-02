package com.sladamos.sport.domain.games.cs;

import java.util.List;

public interface CsScoutRepository {

    List<SteamId> seeds();

    void seed(List<SteamId> players);

    List<CsScoutedPlayer> scouted();

    void keep(CsScoutedPlayer player);
}
