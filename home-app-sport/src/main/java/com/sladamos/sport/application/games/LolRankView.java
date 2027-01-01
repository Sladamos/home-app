package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.lol.LolQueue;
import com.sladamos.sport.domain.games.lol.LolTier;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportLolRankView",
        requiredProperties = {"queue", "tier", "division", "points", "wins", "losses", "crest"})
public record LolRankView(
        LolQueue queue,
        LolTier tier,
        String division,
        int points,
        int wins,
        int losses,
        String crest) {}
