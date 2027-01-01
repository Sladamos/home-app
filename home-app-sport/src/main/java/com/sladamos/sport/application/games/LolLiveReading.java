package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.lol.LolAccount;
import com.sladamos.sport.domain.games.lol.LolLiveGame;
import com.sladamos.sport.domain.games.lol.LolRank;
import com.sladamos.sport.domain.games.lol.LolSummoner;
import java.util.List;
import java.util.Map;

public record LolLiveReading(
        LolAccount account, LolSummoner summoner, LolLiveGame live, Map<String, List<LolRank>> ranks) {

    public LolLiveReading {
        ranks = Map.copyOf(ranks);
    }

    public List<LolRank> ranksOf(String puuid) {
        return ranks.getOrDefault(puuid, List.of());
    }
}
