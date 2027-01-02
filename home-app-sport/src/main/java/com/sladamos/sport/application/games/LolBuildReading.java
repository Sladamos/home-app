package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.lol.LolBuildAdvice;
import com.sladamos.sport.domain.games.lol.LolBuildCheck;
import com.sladamos.sport.domain.games.lol.LolMatchup;
import java.util.Optional;

public record LolBuildReading(LolMatchup matchup, LolBuildAdvice advice, Optional<LolBuildCheck> check) {

    public LolBuildReading {
        check = check == null ? Optional.empty() : check;
    }
}
