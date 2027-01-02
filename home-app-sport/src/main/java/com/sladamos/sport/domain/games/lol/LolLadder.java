package com.sladamos.sport.domain.games.lol;

import java.time.Instant;
import java.util.List;

public record LolLadder(LolProServer server, List<String> puuids, Instant readAt) {

    public LolLadder {
        puuids = puuids == null ? List.of() : List.copyOf(puuids);
    }
}
