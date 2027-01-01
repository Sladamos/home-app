package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportLolMasteryView",
        requiredProperties = {"riotId", "champion", "picture", "level", "points"})
public record LolMasteryView(
        String riotId,
        String champion,
        String picture,
        int level,
        int points) {}
