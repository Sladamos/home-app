package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.lol.LolQueue;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

@Schema(
        name = "SportLolLiveGameView",
        requiredProperties = {"riotId", "queue", "startedAt", "players"})
public record LolLiveGameView(
        String riotId,
        LolQueue queue,
        Instant startedAt,
        List<LolLivePlayerView> players) {

    public LolLiveGameView {
        players = players == null ? List.of() : List.copyOf(players);
    }
}
