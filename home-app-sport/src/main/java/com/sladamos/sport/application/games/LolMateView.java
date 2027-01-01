package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportLolMateView",
        requiredProperties = {"riotId", "icon"})
public record LolMateView(
        String riotId,
        String icon) {}
