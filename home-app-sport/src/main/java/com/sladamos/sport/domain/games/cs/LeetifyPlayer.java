package com.sladamos.sport.domain.games.cs;

import java.util.Optional;

public interface LeetifyPlayer {

    Optional<LeetifyRecord> analysis(SteamId steamId, String key);
}
