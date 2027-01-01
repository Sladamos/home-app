package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.lol.LolQueue;
import com.sladamos.sport.domain.games.lol.LolTier;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(
        name = "SportLolRankPointView",
        requiredProperties = {"riotId", "queue", "at", "score", "tier", "division", "points"})
public record LolRankPointView(
        String riotId,
        LolQueue queue,
        Instant at,
        int score,
        LolTier tier,
        String division,
        int points) {}
