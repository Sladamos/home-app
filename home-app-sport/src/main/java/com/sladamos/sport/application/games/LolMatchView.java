package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.lol.LolQueue;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

@Schema(
        name = "SportLolMatchView",
        requiredProperties = {"id", "queue", "playedAt", "seconds", "splash", "players", "build"})
public record LolMatchView(
        String id,
        LolQueue queue,
        Instant playedAt,
        int seconds,
        String splash,
        List<LolMatchPlayerView> players,
        LolBuildAdviceView build) {

    public LolMatchView {
        players = players == null ? List.of() : List.copyOf(players);
    }

    public LolMatchView withBuild(LolBuildAdviceView advice) {
        return new LolMatchView(id, queue, playedAt, seconds, splash, players, advice);
    }
}
