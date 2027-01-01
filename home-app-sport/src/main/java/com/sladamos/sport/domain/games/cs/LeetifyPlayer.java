package com.sladamos.sport.domain.games.cs;

import java.util.Optional;

public interface LeetifyPlayer {

    Optional<LeetifyRecord> read(SteamId steamId, String key);
}
