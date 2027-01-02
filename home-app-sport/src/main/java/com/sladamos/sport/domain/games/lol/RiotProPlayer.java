package com.sladamos.sport.domain.games.lol;

import java.util.List;
import java.util.Optional;

public interface RiotProPlayer {

    LolLadder ladder(LolProServer server, String key);

    List<String> soloGames(LolProPlayerRef player, String key);

    Optional<LolProGame> game(LolPendingGame game, String key);
}
