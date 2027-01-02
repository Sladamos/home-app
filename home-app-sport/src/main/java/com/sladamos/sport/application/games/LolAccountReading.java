package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.lol.LolAccount;
import com.sladamos.sport.domain.games.lol.LolGame;
import com.sladamos.sport.domain.games.lol.LolLiveGame;
import com.sladamos.sport.domain.games.lol.LolMastery;
import com.sladamos.sport.domain.games.lol.LolRank;
import com.sladamos.sport.domain.games.lol.LolSummoner;
import java.util.List;
import java.util.Optional;

public record LolAccountReading(
        LolAccount account,
        Optional<LolSummoner> summoner,
        List<LolRank> ranks,
        List<LolGame> games,
        List<LolMastery> masteries,
        Optional<LolLiveGame> live,
        String problem) {

    public LolAccountReading {
        summoner = summoner == null ? Optional.empty() : summoner;
        ranks = ranks == null ? List.of() : List.copyOf(ranks);
        games = games == null ? List.of() : List.copyOf(games);
        masteries = masteries == null ? List.of() : List.copyOf(masteries);
        live = live == null ? Optional.empty() : live;
    }

    public boolean plays(String puuid) {
        return summoner.map(found -> found.puuid().equals(puuid)).orElse(false);
    }
}
