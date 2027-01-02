package com.sladamos.sport.domain.games.lol;

import java.util.List;
import java.util.Optional;

public interface RiotPlayer {

    LolSummoner summoner(LolAccount account, String key);

    List<LolRank> ranks(LolPlayerRef player, String key);

    List<LolGame> games(LolPlayerRef player, String key);

    Optional<LolGame> game(String gameId, String key);

    List<LolMastery> masteries(LolPlayerRef player, String key);

    Optional<LolLiveGame> liveGame(LolPlayerRef player, String key);
}
