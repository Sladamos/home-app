package com.sladamos.sport.domain.games.cs;

import java.util.Optional;

public interface CsAccountRepository {

    Optional<SteamId> steamId();

    void save(SteamId steamId);

    void forget();
}
