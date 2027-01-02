package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.cs.CsOutcome;
import com.sladamos.sport.domain.games.cs.CsSource;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

@Schema(
        name = "SportCsMatchView",
        requiredProperties = {
            "id",
            "finishedAt",
            "source",
            "map",
            "outcome",
            "ownScore",
            "otherScore",
            "kills",
            "deaths",
            "assists",
            "damagePerRound",
            "headshotShare",
            "rank",
            "rankChange",
            "players"
        })
public record CsMatchView(
        String id,
        Instant finishedAt,
        CsSource source,
        String map,
        CsOutcome outcome,
        int ownScore,
        int otherScore,
        int kills,
        int deaths,
        int assists,
        int damagePerRound,
        int headshotShare,
        Integer rank,
        Integer rankChange,
        List<CsPlayerView> players) {

    public CsMatchView {
        players = players == null ? List.of() : List.copyOf(players);
    }
}
