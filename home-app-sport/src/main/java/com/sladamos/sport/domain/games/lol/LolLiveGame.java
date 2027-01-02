package com.sladamos.sport.domain.games.lol;

import java.time.Instant;
import java.util.List;

public record LolLiveGame(LolQueue queue, Instant startedAt, List<LolLivePlayer> players) {

    public LolLiveGame {
        players = players == null ? List.of() : List.copyOf(players);
    }
}
