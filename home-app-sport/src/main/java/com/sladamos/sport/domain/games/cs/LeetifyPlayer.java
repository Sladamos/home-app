package com.sladamos.sport.domain.games.cs;

import java.util.List;
import java.util.Optional;

public interface LeetifyPlayer {

    Optional<LeetifyRecord> analysis(SteamId steamId, String key);

    Optional<LeetifyProfile> profile(SteamId steamId, String key);

    List<SteamId> lobbiesOf(SteamId steamId, String key);
}
